package com.agenticsystem.orchestration.model;

import java.util.List;
import java.util.UUID;

public record ExecutionPlanDefinition(
        UUID id,
        UUID taskId,
        String planVersion,
        List<PlanStepDefinition> steps
) {
}
