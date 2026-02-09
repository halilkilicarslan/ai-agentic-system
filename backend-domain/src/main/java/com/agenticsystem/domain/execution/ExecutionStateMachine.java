package com.agenticsystem.domain.execution;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class ExecutionStateMachine {
    private static final Map<ExecutionState, Set<ExecutionState>> TRANSITIONS = buildTransitions();

    private ExecutionStateMachine() {
    }

    public static boolean canTransition(ExecutionState from, ExecutionState to) {
        return TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    public static ExecutionState requireTransition(ExecutionState from, ExecutionState to) {
        if (!canTransition(from, to)) {
            throw new InvalidStateTransitionException(from, to);
        }
        return to;
    }

    private static Map<ExecutionState, Set<ExecutionState>> buildTransitions() {
        EnumMap<ExecutionState, Set<ExecutionState>> transitions = new EnumMap<>(ExecutionState.class);

        transitions.put(ExecutionState.CREATED, EnumSet.of(ExecutionState.QUEUED, ExecutionState.CANCELED));
        transitions.put(ExecutionState.QUEUED, EnumSet.of(ExecutionState.STARTING, ExecutionState.CANCELED, ExecutionState.STALE));
        transitions.put(ExecutionState.STARTING, EnumSet.of(
                ExecutionState.RUNNING,
                ExecutionState.FAILED,
                ExecutionState.FAILED_PROVIDER,
                ExecutionState.CANCELED,
                ExecutionState.STALE,
                ExecutionState.QUARANTINED
        ));
        transitions.put(ExecutionState.RUNNING, EnumSet.of(
                ExecutionState.COMMITTING,
                ExecutionState.FAILED,
                ExecutionState.FAILED_PROVIDER,
                ExecutionState.CANCELED,
                ExecutionState.QUARANTINED
        ));
        transitions.put(ExecutionState.COMMITTING, EnumSet.of(
                ExecutionState.COMPLETED,
                ExecutionState.FAILED,
                ExecutionState.FAILED_PROVIDER,
                ExecutionState.QUARANTINED,
                ExecutionState.HOLD_PENDING
        ));

        transitions.put(ExecutionState.COMPLETED, EnumSet.of(ExecutionState.HOLD_PENDING, ExecutionState.CLEANED));
        transitions.put(ExecutionState.FAILED, EnumSet.of(ExecutionState.HOLD_PENDING, ExecutionState.CLEANED));
        transitions.put(ExecutionState.FAILED_PROVIDER, EnumSet.of(ExecutionState.HOLD_PENDING, ExecutionState.CLEANED));
        transitions.put(ExecutionState.CANCELED, EnumSet.of(ExecutionState.HOLD_PENDING, ExecutionState.CLEANED));
        transitions.put(ExecutionState.STALE, EnumSet.of(ExecutionState.HOLD_PENDING, ExecutionState.CLEANED));
        transitions.put(ExecutionState.QUARANTINED, EnumSet.of(ExecutionState.HOLD_PENDING, ExecutionState.CLEANED));

        transitions.put(ExecutionState.HOLD_PENDING, EnumSet.of(ExecutionState.PRESERVED));
        transitions.put(ExecutionState.PRESERVED, EnumSet.of(ExecutionState.CLEANED));
        transitions.put(ExecutionState.CLEANED, EnumSet.noneOf(ExecutionState.class));

        return transitions;
    }
}
