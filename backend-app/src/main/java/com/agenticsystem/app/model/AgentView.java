package com.agenticsystem.app.model;

import com.agenticsystem.orchestration.model.AgentType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AgentView(
        UUID id,
        UUID orgId,
        UUID teamId,
        String name,
        AgentType agentType,
        String modelProfile,
        List<String> toolAllowlist,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
