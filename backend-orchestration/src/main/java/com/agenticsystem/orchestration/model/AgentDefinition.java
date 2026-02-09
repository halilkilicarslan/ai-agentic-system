package com.agenticsystem.orchestration.model;

import java.time.Instant;
import java.util.UUID;

public record AgentDefinition(
        UUID id,
        UUID orgId,
        UUID projectId,
        String name,
        AgentType agentType,
        boolean enabled,
        UUID modelProfileId,
        UUID policyProfileId,
        UUID budgetProfileId,
        Instant createdAt,
        Instant updatedAt
) {
}
