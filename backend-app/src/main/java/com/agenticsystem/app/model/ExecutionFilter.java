package com.agenticsystem.app.model;

import com.agenticsystem.domain.execution.ExecutionState;

import java.util.List;
import java.util.UUID;

public record ExecutionFilter(
        UUID orgId,
        UUID projectId,
        List<ExecutionState> states
) {
}
