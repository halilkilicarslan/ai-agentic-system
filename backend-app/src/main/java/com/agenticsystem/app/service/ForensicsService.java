package com.agenticsystem.app.service;

import com.agenticsystem.adapters.forensics.ForensicsSnapshotRecord;
import com.agenticsystem.adapters.forensics.ForensicsStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ForensicsService {
    private final ObjectProvider<ForensicsStore> forensicsStoreProvider;
    private final Environment environment;
    private final Map<UUID, SnapshotStatus> snapshotStatus = new ConcurrentHashMap<>();

    public ForensicsService(ObjectProvider<ForensicsStore> forensicsStoreProvider, Environment environment) {
        this.forensicsStoreProvider = forensicsStoreProvider;
        this.environment = environment;
        ensureStoreForStrictProfiles();
    }

    public void markPreserved(UUID executionId, String checksum, String wormPath, String runnerId) {
        ForensicsStore store = forensicsStoreProvider.getIfAvailable();
        if (store != null) {
            store.upsertPreservedSnapshot(executionId, wormPath, checksum);
        }
        snapshotStatus.put(executionId, new SnapshotStatus(checksum, wormPath, runnerId, Instant.now()));
    }

    public SnapshotStatus get(UUID executionId) {
        ForensicsStore store = forensicsStoreProvider.getIfAvailable();
        if (store != null) {
            ForensicsSnapshotRecord snapshot = store.findLatestByExecutionId(executionId);
            if (snapshot != null) {
                store.recordAccess(executionId, snapshot.orgId(), "graphql", "forensics_metadata_read");
                return new SnapshotStatus(snapshot.checksum(), snapshot.wormPath(), "db", snapshot.createdAt());
            }
        }
        return snapshotStatus.get(executionId);
    }

    private void ensureStoreForStrictProfiles() {
        boolean strictProfile = !RuntimeProfileSupport.isLocalProfile(environment);
        if (strictProfile && forensicsStoreProvider.getIfAvailable() == null) {
            throw new IllegalStateException("ForensicsStore is required for staging/prod profiles");
        }
    }

    public record SnapshotStatus(String checksum, String wormPath, String runnerId, Instant updatedAt) {
    }
}
