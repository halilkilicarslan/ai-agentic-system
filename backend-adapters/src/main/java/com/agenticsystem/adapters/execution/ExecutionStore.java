package com.agenticsystem.adapters.execution;

import com.agenticsystem.domain.execution.ExecutionState;

import java.util.List;
import java.util.UUID;

public interface ExecutionStore {
    void createQueuedExecution(UUID executionId, UUID orgId, UUID projectId, long attemptFence, String actor);

    ExecutionRecord updateState(UUID executionId, ExecutionState nextState, String reason, String actor);

    void upsertLegalHold(UUID executionId, String reason, String actor);

    void markLegalHoldReleased(UUID executionId);

    boolean canCleanupExecution(UUID executionId);

    ExecutionRecord findById(UUID executionId);

    List<ExecutionAttemptRecord> listAttempts(UUID executionId);

    ExecutionPageResult list(UUID orgId, UUID projectId, List<ExecutionState> states, int page, int size);
}
