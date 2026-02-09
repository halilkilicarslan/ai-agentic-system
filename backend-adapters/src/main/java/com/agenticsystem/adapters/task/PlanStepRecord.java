package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record PlanStepRecord(
        UUID id,
        int stepNo,
        String title,
        Role role,
        UUID assignedAgentId,
        TaskStatus status,
        Map<String, Object> metadata,
        Instant createdAt
) {
}
