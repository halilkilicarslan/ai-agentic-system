package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.TaskStatus;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TaskEventJdbcStore implements TaskEventStore {
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public TaskEventJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public TaskEventRecord appendTaskEvent(UUID orgId, UUID taskId, String eventType, TaskStatus status, Map<String, Object> payload) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into task_events(id, org_id, task_id, event_type, status, payload, created_at)
                values (?, ?, ?, ?, ?, cast(? as jsonb), now())
                """,
                id,
                orgId,
                taskId,
                eventType,
                status == null ? null : status.name(),
                toJson(payload)
        );
        List<TaskEventRecord> rows = jdbcTemplate.query(
                """
                select id, task_id, event_type, status, payload, created_at
                from task_events
                where id = ?
                """,
                this::mapTaskEvent,
                id
        );
        if (rows.isEmpty()) {
            throw new IllegalStateException("Failed to persist task event");
        }
        return rows.get(0);
    }

    @Override
    public ExecutionEventRecord appendExecutionEvent(UUID orgId, UUID executionId, String eventType, Map<String, Object> payload) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into execution_events(id, org_id, execution_id, event_type, payload, created_at)
                values (?, ?, ?, ?, cast(? as jsonb), now())
                """,
                id,
                orgId,
                executionId,
                eventType,
                toJson(payload)
        );
        List<ExecutionEventRecord> rows = jdbcTemplate.query(
                """
                select id, execution_id, event_type, payload, created_at
                from execution_events
                where id = ?
                """,
                this::mapExecutionEvent,
                id
        );
        if (rows.isEmpty()) {
            throw new IllegalStateException("Failed to persist execution event");
        }
        return rows.get(0);
    }

    @Override
    public List<TaskEventRecord> listTaskEvents(UUID taskId) {
        return jdbcTemplate.query(
                """
                select id, task_id, event_type, status, payload, created_at
                from task_events
                where task_id = ?
                order by created_at asc
                """,
                this::mapTaskEvent,
                taskId
        );
    }

    @Override
    public List<ExecutionEventRecord> listExecutionEvents(UUID executionId) {
        return jdbcTemplate.query(
                """
                select id, execution_id, event_type, payload, created_at
                from execution_events
                where execution_id = ?
                order by created_at asc
                """,
                this::mapExecutionEvent,
                executionId
        );
    }

    private TaskEventRecord mapTaskEvent(ResultSet rs, int rowNum) throws SQLException {
        String status = rs.getString("status");
        return new TaskEventRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("task_id")),
                rs.getString("event_type"),
                status == null || status.isBlank() ? null : TaskStatus.valueOf(status),
                parsePayload(rs.getString("payload")),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private ExecutionEventRecord mapExecutionEvent(ResultSet rs, int rowNum) throws SQLException {
        return new ExecutionEventRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("execution_id")),
                rs.getString("event_type"),
                parsePayload(rs.getString("payload")),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private Map<String, Object> parsePayload(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse task/execution event payload", ex);
        }
    }

    private String toJson(Map<String, Object> payload) {
        try {
            Map<String, Object> value = payload == null ? Map.of() : new LinkedHashMap<>(payload);
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize task/execution event payload", ex);
        }
    }
}
