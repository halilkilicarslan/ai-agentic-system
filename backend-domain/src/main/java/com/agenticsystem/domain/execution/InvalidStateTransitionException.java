package com.agenticsystem.domain.execution;

public final class InvalidStateTransitionException extends RuntimeException {
    public InvalidStateTransitionException(ExecutionState from, ExecutionState to) {
        super("Invalid execution transition from " + from + " to " + to);
    }
}
