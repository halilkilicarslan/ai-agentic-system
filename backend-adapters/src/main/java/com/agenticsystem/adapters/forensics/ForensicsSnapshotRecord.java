package com.agenticsystem.adapters.forensics;

import java.time.Instant;
import java.util.UUID;

public record ForensicsSnapshotRecord(
        UUID executionId,
        UUID orgId,
        String wormPath,
        String checksum,
        String status,
        Instant createdAt
) {
}
