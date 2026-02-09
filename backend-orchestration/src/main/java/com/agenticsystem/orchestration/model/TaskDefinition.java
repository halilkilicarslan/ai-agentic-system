package com.agenticsystem.orchestration.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TaskDefinition(
        UUID id,
        UUID orgId,
        UUID projectId,
        UUID teamId,
        String title,
        String description,
        TaskMode mode,
        RiskLevel risk,
        TaskStatus status,
        List<String> labels,
        List<String> repoPathsHint,
        boolean requiresApproval,
        Instant createdAt,
        Instant updatedAt
) {
}
