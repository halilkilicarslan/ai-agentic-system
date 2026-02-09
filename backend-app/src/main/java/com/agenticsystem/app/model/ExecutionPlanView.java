package com.agenticsystem.app.model;

import com.agenticsystem.orchestration.model.TaskMode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ExecutionPlanView(
        UUID id,
        UUID taskId,
        long planVersion,
        TaskMode routingMode,
        Instant createdAt,
        List<PlanStepView> steps
) {
}
