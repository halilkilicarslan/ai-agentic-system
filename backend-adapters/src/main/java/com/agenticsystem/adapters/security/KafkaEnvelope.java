package com.agenticsystem.adapters.security;

import java.time.Instant;
import java.util.Map;

public record KafkaEnvelope(
        String schemaVersion,
        String messageType,
        Instant producedAt,
        long ttlMs,
        String signature,
        String kid,
        Map<String, Object> payload
) {
}
