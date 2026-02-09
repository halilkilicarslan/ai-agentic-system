package com.agenticsystem.adapters.execution;

import com.agenticsystem.domain.execution.ExecutionState;

import java.time.Instant;
import java.util.UUID;

public record ExecutionAttemptRecord(
        UUID id,
        UUID executionId,
        int attemptNo,
        long attemptFence,
        ExecutionState state,
        Instant createdAt
) {
}
