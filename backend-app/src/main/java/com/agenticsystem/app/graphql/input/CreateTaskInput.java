package com.agenticsystem.app.graphql.input;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.TaskMode;

import java.util.UUID;

public record CreateTaskInput(
        UUID orgId,
        UUID projectId,
        UUID teamId,
        String title,
        String description,
        TaskMode mode,
        RiskLevel riskLevel,
        Boolean requiresApproval
) {
}
