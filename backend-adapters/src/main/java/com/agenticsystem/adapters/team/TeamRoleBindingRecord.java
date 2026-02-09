package com.agenticsystem.adapters.team;

import com.agenticsystem.orchestration.model.Role;

import java.time.Instant;
import java.util.UUID;

public record TeamRoleBindingRecord(
        UUID id,
        UUID teamId,
        Role role,
        UUID primaryAgentId,
        UUID secondaryAgentId,
        Instant updatedAt
) {
}
