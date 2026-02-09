package com.agenticsystem.orchestration.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record TeamRoleBindingDefinition(
        UUID id,
        UUID teamId,
        Role role,
        UUID agentId,
        int priority,
        boolean isPrimary,
        Map<String, Object> constraints,
        Instant createdAt
) {
}
