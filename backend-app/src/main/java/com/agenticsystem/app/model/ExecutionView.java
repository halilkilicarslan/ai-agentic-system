package com.agenticsystem.app.model;

import com.agenticsystem.domain.execution.ExecutionState;

import java.time.Instant;
import java.util.UUID;

public record ExecutionView(
        UUID id,
        UUID orgId,
        UUID projectId,
        ExecutionState state,
        long attemptFence,
        Instant createdAt,
        Instant updatedAt
) {
}
