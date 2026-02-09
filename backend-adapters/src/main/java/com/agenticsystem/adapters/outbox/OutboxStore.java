package com.agenticsystem.adapters.outbox;

import com.agenticsystem.adapters.security.KafkaEnvelope;

import java.util.List;

public interface OutboxStore {
    long enqueue(String aggregateType, String aggregateId, String eventType, String topic, String key, KafkaEnvelope envelope);

    List<OutboxEventRecord> fetchUnpublished(int limit);

    void markPublished(long outboxId);

    void incrementPublishAttempts(long outboxId);
}
