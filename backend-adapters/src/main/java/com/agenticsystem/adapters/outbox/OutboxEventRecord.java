package com.agenticsystem.adapters.outbox;

import com.agenticsystem.adapters.security.KafkaEnvelope;

public record OutboxEventRecord(
        long id,
        String topic,
        String key,
        KafkaEnvelope envelope,
        int publishAttempts
) {
}
