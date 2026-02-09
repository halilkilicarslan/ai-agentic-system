package com.agenticsystem.adapters.task;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ExecutionEventRecord(
        UUID id,
        UUID executionId,
        String eventType,
        Map<String, Object> payload,
        Instant createdAt
) {
}
