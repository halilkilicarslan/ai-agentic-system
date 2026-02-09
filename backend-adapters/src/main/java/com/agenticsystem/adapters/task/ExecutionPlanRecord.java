package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.TaskMode;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ExecutionPlanRecord(
        UUID id,
        UUID taskId,
        long planVersion,
        TaskMode routingMode,
        Instant createdAt,
        List<PlanStepRecord> steps
) {
}
