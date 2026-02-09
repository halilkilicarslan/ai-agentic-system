package com.agenticsystem.app.graphql.input;

import com.agenticsystem.orchestration.model.AgentType;

import java.util.List;
import java.util.UUID;

public record CreateAgentInput(
        UUID orgId,
        UUID teamId,
        String name,
        AgentType agentType,
        String modelProfile,
        List<String> toolAllowlist,
        Boolean active
) {
}
