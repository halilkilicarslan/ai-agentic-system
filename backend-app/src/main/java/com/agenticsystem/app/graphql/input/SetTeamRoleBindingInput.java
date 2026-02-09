package com.agenticsystem.app.graphql.input;

import com.agenticsystem.orchestration.model.Role;

import java.util.UUID;

public record SetTeamRoleBindingInput(
        UUID teamId,
        Role role,
        UUID primaryAgentId,
        UUID secondaryAgentId
) {
}
