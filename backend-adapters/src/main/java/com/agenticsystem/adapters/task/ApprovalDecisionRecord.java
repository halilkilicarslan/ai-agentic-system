package com.agenticsystem.adapters.task;

import java.time.Instant;
import java.util.UUID;

public record ApprovalDecisionRecord(
        UUID id,
        UUID orgId,
        UUID taskId,
        boolean approved,
        String reviewer,
        String reason,
        Instant createdAt
) {
}
