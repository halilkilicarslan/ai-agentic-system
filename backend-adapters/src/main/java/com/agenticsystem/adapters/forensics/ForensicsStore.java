package com.agenticsystem.adapters.forensics;

import java.util.UUID;

public interface ForensicsStore {
    void upsertPreservedSnapshot(UUID executionId, String wormPath, String checksum);

    ForensicsSnapshotRecord findLatestByExecutionId(UUID executionId);

    void recordAccess(UUID executionId, UUID orgId, String actor, String details);
}
