package com.agenticsystem.adapters.outbox;

import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class OutboxJdbcStore implements OutboxStore {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public OutboxJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public long enqueue(
            String aggregateType,
            String aggregateId,
            String eventType,
            String topic,
            String key,
            KafkaEnvelope envelope
    ) {
        try {
            ObjectNode payload = objectMapper.createObjectNode();
            payload.put("topic", topic);
            payload.put("key", key);
            payload.set("envelope", objectMapper.valueToTree(envelope));

            Long outboxId = jdbcTemplate.queryForObject(
                    """
                    insert into outbox_events(aggregate_type, aggregate_id, event_type, payload, created_at, publish_attempts)
                    values (?, ?, ?, cast(? as jsonb), now(), 0)
                    returning id
                    """,
                    Long.class,
                    aggregateType,
                    aggregateId,
                    eventType,
                    payload.toString()
            );
            if (outboxId == null) {
                throw new IllegalStateException("Failed to create outbox event for " + eventType);
            }
            return outboxId;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize outbox payload", ex);
        }
    }

    @Override
    public List<OutboxEventRecord> fetchUnpublished(int limit) {
        return jdbcTemplate.query(
                """
                select id, payload, publish_attempts
                from outbox_events
                where published_at is null
                order by id asc
                limit ?
                """,
                (rs, idx) -> {
                    try {
                        JsonNode payload = objectMapper.readTree(rs.getString("payload"));
                        KafkaEnvelope envelope = objectMapper.treeToValue(payload.path("envelope"), KafkaEnvelope.class);
                        return new OutboxEventRecord(
                                rs.getLong("id"),
                                payload.path("topic").asText(),
                                payload.path("key").asText(),
                                envelope,
                                rs.getInt("publish_attempts")
                        );
                    } catch (Exception ex) {
                        throw new IllegalStateException("Failed to parse outbox payload", ex);
                    }
                },
                Math.max(limit, 1)
        );
    }

    @Override
    @Transactional
    public void markPublished(long outboxId) {
        jdbcTemplate.update("update outbox_events set published_at = now() where id = ?", outboxId);
    }

    @Override
    @Transactional
    public void incrementPublishAttempts(long outboxId) {
        jdbcTemplate.update(
                "update outbox_events set publish_attempts = publish_attempts + 1 where id = ?",
                outboxId
        );
    }
}
