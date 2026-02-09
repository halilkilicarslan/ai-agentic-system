package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TaskStatus;

import java.util.List;
import java.util.UUID;

public interface TaskStore {
    TaskRecord create(
            UUID orgId,
            UUID projectId,
            UUID teamId,
            String title,
            String description,
            TaskMode mode,
            RiskLevel riskLevel,
            boolean requiresApproval,
            String createdBy
    );

    TaskRecord updateStatus(UUID taskId, TaskStatus status, String actor);

    TaskRecord assignAgent(UUID taskId, UUID agentId, String actor);

    TaskRecord find(UUID taskId);

    List<TaskRecord> list(UUID orgId, UUID teamId, List<TaskStatus> statuses);
}
