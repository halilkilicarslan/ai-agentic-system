package com.agenticsystem.app;

import com.agenticsystem.adapters.pq.PqManifestSet;
import com.agenticsystem.adapters.pq.PqRegistrySnapshot;
import com.agenticsystem.adapters.pq.PqRegistryStore;
import com.agenticsystem.app.graphql.input.PqQueryInput;
import com.agenticsystem.app.graphql.input.PublishPqManifestInput;
import com.agenticsystem.app.graphql.input.SwitchPqActiveSetInput;
import com.agenticsystem.app.service.PqRegistryService;
import com.agenticsystem.domain.pq.PqManifest;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PqRegistryServiceTest {

    @Test
    void shouldRequireRollbackAuthorizationForLowerBuildSwitch() {
        PqRegistryService service = new PqRegistryService(emptyProvider(), new SimpleMeterRegistry());

        service.publish(new PublishPqManifestInput(
                "1.0.0",
                200,
                Instant.now(),
                "sig",
                "kid",
                List.of(new PqQueryInput("q1", "hash-1", "query"))
        ), "test");

        service.publish(new PublishPqManifestInput(
                "1.0.0",
                150,
                Instant.now(),
                "sig",
                "kid",
                List.of(new PqQueryInput("q2", "hash-2", "query"))
        ), "test");

        UUID rollbackSet = service.status().activeSetId();
        assertThrows(IllegalArgumentException.class, () ->
                service.switchActive(new SwitchPqActiveSetInput(rollbackSet, 150, false, 120), "test")
        );
    }

    @Test
    void shouldMatchKnownHashesFromActiveSet() {
        PqRegistryService service = new PqRegistryService(emptyProvider(), new SimpleMeterRegistry());

        service.publish(new PublishPqManifestInput(
                "1.0.0",
                10,
                Instant.now(),
                "sig",
                "kid",
                List.of(new PqQueryInput("q1", "hash-ok", "query"))
        ), "test");

        assertTrue(service.isKnownHash("hash-ok"));
        assertFalse(service.isKnownHash("hash-missing"));
    }

    @Test
    void shouldLoadManifestSetFromDatabaseWhenMissingInMemoryCache() {
        UUID setId = UUID.randomUUID();
        FakePqRegistryStore store = new FakePqRegistryStore();
        store.putManifest(new PqManifestSet(setId, 10L, Set.of("hash-10")));

        PqRegistryService service = new PqRegistryService(providerOf(store), new SimpleMeterRegistry());
        service.switchActive(new SwitchPqActiveSetInput(setId, 10L, false, 60), "test");

        assertEquals(setId, service.status().activeSetId());
        assertTrue(service.isKnownHash("hash-10"));
        assertEquals(setId, store.lastSwitchedSetId);
    }

    @Test
    void shouldAllowPreviousManifestHashesOnlyDuringGraceWindow() {
        FakePqRegistryStore store = new FakePqRegistryStore();
        PqRegistryService service = new PqRegistryService(providerOf(store), new SimpleMeterRegistry());

        service.publish(new PublishPqManifestInput(
                "1.0.0",
                10L,
                Instant.now(),
                "sig",
                "kid",
                List.of(new PqQueryInput("old", "hash-old", "query"))
        ), "test");
        UUID oldSetId = store.findSetIdByBuildId(10L);
        service.switchActive(new SwitchPqActiveSetInput(oldSetId, 10L, false, 120), "test");

        service.publish(new PublishPqManifestInput(
                "1.0.0",
                20L,
                Instant.now(),
                "sig",
                "kid",
                List.of(new PqQueryInput("new", "hash-new", "query"))
        ), "test");
        UUID newSetId = store.findSetIdByBuildId(20L);
        service.switchActive(new SwitchPqActiveSetInput(newSetId, 20L, false, 120), "test");

        assertTrue(service.isKnownHash("hash-new"));
        assertTrue(service.isKnownHash("hash-old"));
        assertFalse(service.isKnownHash("hash-unknown"));
        assertFalse(service.isKnownHashAt("hash-old", Instant.now().plusSeconds(7_201)));
    }

    @Test
    void shouldRejectSwitchWhenCandidateBuildDoesNotMatchSetBuild() {
        UUID setId = UUID.randomUUID();
        FakePqRegistryStore store = new FakePqRegistryStore();
        store.putManifest(new PqManifestSet(setId, 200L, Set.of("hash-200")));

        PqRegistryService service = new PqRegistryService(providerOf(store), new SimpleMeterRegistry());

        assertThrows(IllegalArgumentException.class, () ->
                service.switchActive(new SwitchPqActiveSetInput(setId, 150L, false, 60), "test")
        );
    }

    private static <T> ObjectProvider<T> emptyProvider() {
        return providerOf(null);
    }

    private static <T> ObjectProvider<T> providerOf(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }
        };
    }

    private static final class FakePqRegistryStore implements PqRegistryStore {
        private final Map<UUID, PqManifestSet> sets = new HashMap<>();
        private final Map<Long, UUID> buildIndex = new HashMap<>();
        private UUID lastSwitchedSetId;
        private Instant lastGraceUntil;

        @Override
        public UUID appendManifest(PqManifest manifest, String actor) {
            UUID id = UUID.randomUUID();
            Set<String> hashes = manifest.queries().stream().map(query -> query.hash()).collect(java.util.stream.Collectors.toSet());
            sets.put(id, new PqManifestSet(id, manifest.buildId(), hashes));
            buildIndex.put(manifest.buildId(), id);
            return id;
        }

        @Override
        public void switchActive(UUID setId, Instant graceUntil, String actor, boolean rollbackAuthorized) {
            this.lastSwitchedSetId = setId;
            this.lastGraceUntil = graceUntil;
        }

        @Override
        public PqRegistrySnapshot loadActiveSnapshot() {
            if (lastSwitchedSetId == null) {
                return null;
            }
            PqManifestSet set = sets.get(lastSwitchedSetId);
            if (set == null) {
                return null;
            }
            return new PqRegistrySnapshot(set.setId(), set.buildId(), lastGraceUntil, set.hashes(), Set.of());
        }

        @Override
        public PqManifestSet loadManifestSet(UUID setId) {
            return sets.get(setId);
        }

        private void putManifest(PqManifestSet manifestSet) {
            sets.put(manifestSet.setId(), manifestSet);
            buildIndex.put(manifestSet.buildId(), manifestSet.setId());
        }

        private UUID findSetIdByBuildId(long buildId) {
            return buildIndex.get(buildId);
        }
    }
}
