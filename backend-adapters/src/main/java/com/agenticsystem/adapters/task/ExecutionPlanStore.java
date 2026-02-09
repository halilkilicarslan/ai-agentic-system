package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.TaskMode;

import java.util.List;
import java.util.UUID;

public interface ExecutionPlanStore {
    ExecutionPlanRecord upsertPlan(
            UUID orgId,
            UUID taskId,
            long planVersion,
            TaskMode routingMode,
            List<PlanStepRecord> steps
    );

    ExecutionPlanRecord findByTaskId(UUID taskId);
}
