package com.agenticsystem.adapters.execution;

import com.agenticsystem.domain.execution.ExecutionState;

import java.time.Instant;
import java.util.UUID;

public record ExecutionRecord(
        UUID id,
        UUID orgId,
        UUID projectId,
        ExecutionState state,
        long attemptFence,
        Instant createdAt,
        Instant updatedAt
) {
}
