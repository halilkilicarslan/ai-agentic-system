package com.agenticsystem.app.model;

import com.agenticsystem.domain.execution.ExecutionState;

import java.time.Instant;
import java.util.UUID;

public record ExecutionAttemptView(
        UUID id,
        UUID executionId,
        int attemptNo,
        long attemptFence,
        ExecutionState state,
        Instant createdAt
) {
}
