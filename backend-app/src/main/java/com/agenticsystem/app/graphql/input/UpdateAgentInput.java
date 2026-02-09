package com.agenticsystem.app.graphql.input;

import java.util.List;
import java.util.UUID;

public record UpdateAgentInput(
        UUID agentId,
        String name,
        String modelProfile,
        List<String> toolAllowlist,
        Boolean active
) {
}
