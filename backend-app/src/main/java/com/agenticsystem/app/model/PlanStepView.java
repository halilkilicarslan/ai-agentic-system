package com.agenticsystem.app.model;

import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskStatus;

import java.util.Map;
import java.util.UUID;

public record PlanStepView(
        UUID id,
        int stepNo,
        String title,
        Role role,
        UUID assignedAgentId,
        TaskStatus status,
        Map<String, Object> metadata
) {
}
