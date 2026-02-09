package com.agenticsystem.app.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ExecutionEventView(
        UUID id,
        UUID executionId,
        String eventType,
        Map<String, Object> payload,
        Instant createdAt
) {
}
