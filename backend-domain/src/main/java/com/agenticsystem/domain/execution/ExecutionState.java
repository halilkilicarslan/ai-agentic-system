package com.agenticsystem.domain.execution;

public enum ExecutionState {
    CREATED,
    QUEUED,
    STARTING,
    RUNNING,
    COMMITTING,
    COMPLETED,
    FAILED,
    FAILED_PROVIDER,
    CANCELED,
    STALE,
    QUARANTINED,
    HOLD_PENDING,
    PRESERVED,
    CLEANED;

    public boolean isTerminal() {
        return switch (this) {
            case COMPLETED, FAILED, FAILED_PROVIDER, CANCELED, STALE, QUARANTINED, CLEANED -> true;
            default -> false;
        };
    }
}
