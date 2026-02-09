package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TaskStatus;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ExecutionPlanJdbcStore implements ExecutionPlanStore {
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ExecutionPlanJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public ExecutionPlanRecord upsertPlan(
            UUID orgId,
            UUID taskId,
            long planVersion,
            TaskMode routingMode,
            List<PlanStepRecord> steps
    ) {
        UUID planId = jdbcTemplate.queryForObject(
                """
                insert into execution_plans(id, org_id, task_id, plan_version, routing_mode, created_at)
                values (gen_random_uuid(), ?, ?, ?, ?, now())
                on conflict (task_id) do update
                set plan_version = excluded.plan_version,
                    routing_mode = excluded.routing_mode,
                    created_at = excluded.created_at
                returning id
                """,
                UUID.class,
                orgId,
                taskId,
                planVersion,
                routingMode.name()
        );

        if (planId == null) {
            throw new IllegalStateException("Failed to persist execution plan for task " + taskId);
        }

        jdbcTemplate.update("delete from plan_steps where plan_id = ?", planId);
        for (PlanStepRecord step : steps) {
            UUID stepId = step.id() == null ? UUID.randomUUID() : step.id();
            jdbcTemplate.update(
                    """
                    insert into plan_steps(id, org_id, plan_id, step_no, title, role, assigned_agent_id, status, metadata, created_at)
                    values (?, ?, ?, ?, ?, ?, ?, ?, cast(? as jsonb), ?)
                    """,
                    stepId,
                    orgId,
                    planId,
                    step.stepNo(),
                    step.title(),
                    step.role().name(),
                    step.assignedAgentId(),
                    step.status().name(),
                    toJson(step.metadata()),
                    Timestamp.from(step.createdAt() == null ? Instant.now() : step.createdAt())
            );
        }

        return findByTaskId(taskId);
    }

    @Override
    public ExecutionPlanRecord findByTaskId(UUID taskId) {
        List<ExecutionPlanRecord> plans = jdbcTemplate.query(
                """
                select id, task_id, plan_version, routing_mode, created_at
                from execution_plans
                where task_id = ?
                """,
                this::mapPlan,
                taskId
        );
        if (plans.isEmpty()) {
            return null;
        }

        ExecutionPlanRecord plan = plans.get(0);
        List<PlanStepRecord> steps = jdbcTemplate.query(
                """
                select id, step_no, title, role, assigned_agent_id, status, metadata, created_at
                from plan_steps
                where plan_id = ?
                order by step_no asc
                """,
                this::mapStep,
                plan.id()
        );

        return new ExecutionPlanRecord(
                plan.id(),
                plan.taskId(),
                plan.planVersion(),
                plan.routingMode(),
                plan.createdAt(),
                steps
        );
    }

    private ExecutionPlanRecord mapPlan(ResultSet rs, int rowNum) throws SQLException {
        return new ExecutionPlanRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("task_id")),
                rs.getLong("plan_version"),
                TaskMode.valueOf(rs.getString("routing_mode")),
                rs.getTimestamp("created_at").toInstant(),
                List.of()
        );
    }

    private PlanStepRecord mapStep(ResultSet rs, int rowNum) throws SQLException {
        return new PlanStepRecord(
                UUID.fromString(rs.getString("id")),
                rs.getInt("step_no"),
                rs.getString("title"),
                Role.valueOf(rs.getString("role")),
                optionalUuid(rs.getString("assigned_agent_id")),
                TaskStatus.valueOf(rs.getString("status")),
                parseMetadata(rs.getString("metadata")),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private Map<String, Object> parseMetadata(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse plan step metadata", ex);
        }
    }

    private String toJson(Map<String, Object> value) {
        try {
            Map<String, Object> payload = value == null ? Map.of() : new LinkedHashMap<>(value);
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize plan step metadata", ex);
        }
    }

    private static UUID optionalUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return UUID.fromString(value);
    }
}
