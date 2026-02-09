package com.agenticsystem.app.model;

import com.agenticsystem.orchestration.model.Role;

import java.time.Instant;
import java.util.UUID;

public record TeamRoleBindingView(
        UUID id,
        UUID teamId,
        Role role,
        UUID primaryAgentId,
        UUID secondaryAgentId,
        Instant updatedAt
) {
}
