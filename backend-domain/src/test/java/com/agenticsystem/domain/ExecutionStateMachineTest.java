package com.agenticsystem.domain;

import com.agenticsystem.domain.execution.ExecutionState;
import com.agenticsystem.domain.execution.ExecutionStateMachine;
import com.agenticsystem.domain.execution.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExecutionStateMachineTest {

    @Test
    void shouldAllowHappyPathTransition() {
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.CREATED, ExecutionState.QUEUED));
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.QUEUED, ExecutionState.STARTING));
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.STARTING, ExecutionState.RUNNING));
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.RUNNING, ExecutionState.COMMITTING));
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.COMMITTING, ExecutionState.COMPLETED));
    }

    @Test
    void shouldRejectInvalidTransition() {
        assertFalse(ExecutionStateMachine.canTransition(ExecutionState.CREATED, ExecutionState.RUNNING));
        assertThrows(
                InvalidStateTransitionException.class,
                () -> ExecutionStateMachine.requireTransition(ExecutionState.CREATED, ExecutionState.RUNNING)
        );
    }

    @Test
    void shouldAllowLegalHoldLifecycle() {
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.COMPLETED, ExecutionState.HOLD_PENDING));
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.HOLD_PENDING, ExecutionState.PRESERVED));
        assertTrue(ExecutionStateMachine.canTransition(ExecutionState.PRESERVED, ExecutionState.CLEANED));
    }
}
