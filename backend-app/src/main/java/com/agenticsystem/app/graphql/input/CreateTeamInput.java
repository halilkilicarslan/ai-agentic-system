package com.agenticsystem.app.graphql.input;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.TaskMode;

import java.util.UUID;

public record CreateTeamInput(
        UUID orgId,
        UUID projectId,
        String name,
        TaskMode defaultMode,
        RiskLevel riskLevel
) {
}
