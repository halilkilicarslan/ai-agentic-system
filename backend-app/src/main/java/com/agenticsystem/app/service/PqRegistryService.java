package com.agenticsystem.app.service;

import com.agenticsystem.adapters.pq.PqManifestSet;
import com.agenticsystem.adapters.pq.PqRegistrySnapshot;
import com.agenticsystem.adapters.pq.PqRegistryStore;
import com.agenticsystem.app.graphql.input.PqQueryInput;
import com.agenticsystem.app.graphql.input.PublishPqManifestInput;
import com.agenticsystem.app.graphql.input.SwitchPqActiveSetInput;
import com.agenticsystem.app.model.PqRegistryStatusView;
import com.agenticsystem.domain.pq.PqAntiReplayPolicy;
import com.agenticsystem.domain.pq.PqManifest;
import com.agenticsystem.domain.pq.PqQueryRef;
import com.agenticsystem.domain.pq.PqSwitchDecision;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class PqRegistryService {
    private final PqAntiReplayPolicy antiReplayPolicy = new PqAntiReplayPolicy();
    private final AtomicReference<PqRegistrySnapshot> active = new AtomicReference<>();
    private final Map<UUID, ManifestSet> manifests = new HashMap<>();
    private final ObjectProvider<PqRegistryStore> jdbcStoreProvider;
    private final Counter rollbackCounter;
    private final AtomicInteger graceModeValue = new AtomicInteger(0);

    public PqRegistryService(ObjectProvider<PqRegistryStore> jdbcStoreProvider, MeterRegistry meterRegistry) {
        this.jdbcStoreProvider = jdbcStoreProvider;
        this.rollbackCounter = Counter.builder("pq_manifest_rollback_count").register(meterRegistry);
        Gauge.builder("pq_grace_mode_enabled", graceModeValue, AtomicInteger::get).register(meterRegistry);
    }

    public synchronized PqRegistryStatusView publish(PublishPqManifestInput input, String actor) {
        PqManifest manifest = new PqManifest(
                input.buildId(),
                input.schemaVersion(),
                input.generatedAt(),
                input.signature(),
                input.kid(),
                input.queries().stream()
                        .map(q -> new PqQueryRef(q.name(), q.hash(), q.operationType()))
                        .toList()
        );

        UUID setId;
        PqRegistryStore jdbcStore = jdbcStoreProvider.getIfAvailable();
        if (jdbcStore != null) {
            setId = jdbcStore.appendManifest(manifest, actor);
        } else {
            setId = UUID.randomUUID();
        }

        Set<String> hashes = new HashSet<>();
        for (PqQueryInput query : input.queries()) {
            hashes.add(query.hash());
        }
        manifests.put(setId, new ManifestSet(setId, input.buildId(), hashes));

        PqRegistrySnapshot current = active.get();
        if (current == null) {
            active.set(new PqRegistrySnapshot(setId, input.buildId(), null, hashes, Set.of()));
            if (jdbcStore != null) {
                jdbcStore.switchActive(setId, null, actor, false);
            }
        }

        return status();
    }

    public synchronized PqRegistryStatusView switchActive(SwitchPqActiveSetInput input, String actor) {
        PqRegistryStore jdbcStore = jdbcStoreProvider.getIfAvailable();
        ManifestSet candidate = manifests.get(input.activeSetId());
        if (candidate == null && jdbcStore != null) {
            PqManifestSet persisted = jdbcStore.loadManifestSet(input.activeSetId());
            if (persisted != null) {
                candidate = new ManifestSet(persisted.setId(), persisted.buildId(), persisted.hashes());
                manifests.put(candidate.setId(), candidate);
            }
        }
        if (candidate == null) {
            throw new IllegalArgumentException("Unknown PQ set: " + input.activeSetId());
        }
        if (candidate.buildId() != input.candidateBuildId()) {
            throw new IllegalArgumentException("Candidate build id mismatch for set: " + input.activeSetId());
        }

        long currentBuild = active.get() == null ? 0 : active.get().activeBuildId();
        PqSwitchDecision decision = antiReplayPolicy.evaluateSwitch(
                currentBuild,
                candidate.buildId(),
                input.rollbackAuthorized()
        );
        if (!decision.allowed()) {
            throw new IllegalArgumentException("PQ switch denied: " + decision.reason());
        }

        Duration grace = antiReplayPolicy.validateGraceWindow(
                input.requestedGraceSeconds() == null ? null : Duration.ofSeconds(input.requestedGraceSeconds())
        );
        Instant graceUntil = Instant.now().plus(grace);
        if (input.rollbackAuthorized() && candidate.buildId() < currentBuild) {
            rollbackCounter.increment();
        }
        Set<String> previousHashes = active.get() == null ? Set.of() : active.get().activeHashes();
        PqRegistrySnapshot snapshot = new PqRegistrySnapshot(
                candidate.setId(),
                candidate.buildId(),
                graceUntil,
                candidate.hashes(),
                previousHashes
        );
        active.set(snapshot);
        graceModeValue.set(snapshot.graceEnabled(Instant.now()) ? 1 : 0);

        if (jdbcStore != null) {
            jdbcStore.switchActive(candidate.setId(), graceUntil, actor, input.rollbackAuthorized());
        }

        return status();
    }

    public boolean isKnownHash(String hash) {
        return isKnownHashAt(hash, Instant.now());
    }

    public boolean isKnownHashAt(String hash, Instant now) {
        PqRegistrySnapshot snapshot = active.get();
        if (snapshot == null) {
            return false;
        }
        return antiReplayPolicy.isKnownHash(hash, snapshot.allowedHashes(now).stream().map(h -> new PqQueryRef("", h, "")).toList());
    }

    public PqRegistryStatusView status() {
        PqRegistrySnapshot snapshot = active.get();
        if (snapshot == null) {
            graceModeValue.set(0);
            return new PqRegistryStatusView(null, null, false, null);
        }
        graceModeValue.set(snapshot.graceEnabled(Instant.now()) ? 1 : 0);
        return new PqRegistryStatusView(
                snapshot.activeSetId(),
                snapshot.activeBuildId(),
                snapshot.graceEnabled(Instant.now()),
                snapshot.graceUntil()
        );
    }

    public synchronized void seedFromDatabaseIfPresent() {
        PqRegistryStore jdbcStore = jdbcStoreProvider.getIfAvailable();
        if (jdbcStore == null) {
            return;
        }
        PqRegistrySnapshot snapshot = jdbcStore.loadActiveSnapshot();
        if (snapshot != null) {
            active.set(snapshot);
            manifests.put(snapshot.activeSetId(), new ManifestSet(snapshot.activeSetId(), snapshot.activeBuildId(), snapshot.activeHashes()));
        }
    }

    private record ManifestSet(UUID setId, long buildId, Set<String> hashes) {
    }
}
