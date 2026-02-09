package com.agenticsystem.app.model;

import com.agenticsystem.orchestration.model.TaskStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record TaskEventView(
        UUID id,
        UUID taskId,
        String eventType,
        TaskStatus status,
        Map<String, Object> payload,
        Instant createdAt
) {
}
