package com.agenticsystem.orchestration.model;

import java.time.Instant;
import java.util.UUID;

public record TeamDefinition(
        UUID id,
        UUID orgId,
        UUID projectId,
        String name,
        TaskMode defaultMode,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
}
