package com.agenticsystem.adapters.team;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.TaskMode;

import java.time.Instant;
import java.util.UUID;

public record TeamRecord(
        UUID id,
        UUID orgId,
        UUID projectId,
        String name,
        TaskMode defaultMode,
        RiskLevel riskLevel,
        Instant createdAt,
        Instant updatedAt
) {
}
