package com.agenticsystem.app.model;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TaskStatus;

import java.time.Instant;
import java.util.UUID;

public record TaskView(
        UUID id,
        UUID orgId,
        UUID projectId,
        UUID teamId,
        String title,
        String description,
        TaskMode mode,
        TaskStatus status,
        RiskLevel riskLevel,
        boolean requiresApproval,
        UUID assigneeAgentId,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {
}
