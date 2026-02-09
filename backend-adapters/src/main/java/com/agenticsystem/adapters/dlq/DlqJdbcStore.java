package com.agenticsystem.adapters.dlq;

import com.agenticsystem.adapters.security.KafkaEnvelope;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class DlqJdbcStore implements DlqStore {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public DlqJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public long enqueue(String reason, KafkaEnvelope envelope) {
        try {
            Long id = jdbcTemplate.queryForObject(
                    """
                    insert into execution_dlq_events(reason, payload, created_at)
                    values (?, cast(? as jsonb), now())
                    returning id
                    """,
                    Long.class,
                    reason,
                    objectMapper.writeValueAsString(envelope)
            );
            if (id == null) {
                throw new IllegalStateException("Failed to persist DLQ event");
            }
            return id;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to enqueue DLQ event", ex);
        }
    }

    @Override
    public List<DlqEventRecord> fetchPending(int limit) {
        return jdbcTemplate.query(
                """
                select id, reason, payload
                from execution_dlq_events
                where redriven_at is null
                order by id asc
                limit ?
                """,
                (rs, idx) -> {
                    try {
                        JsonNode payloadNode = objectMapper.readTree(rs.getString("payload"));
                        KafkaEnvelope envelope = objectMapper.treeToValue(payloadNode, KafkaEnvelope.class);
                        return new DlqEventRecord(rs.getLong("id"), rs.getString("reason"), envelope);
                    } catch (Exception ex) {
                        throw new IllegalStateException("Failed to parse DLQ payload", ex);
                    }
                },
                Math.max(1, limit)
        );
    }

    @Override
    @Transactional
    public void markRedriven(long id) {
        jdbcTemplate.update(
                "update execution_dlq_events set redriven_at = now() where id = ?",
                id
        );
    }
}
