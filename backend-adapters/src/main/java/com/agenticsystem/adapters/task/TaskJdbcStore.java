package com.agenticsystem.adapters.task;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.TaskMode;
import com.agenticsystem.orchestration.model.TaskStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TaskJdbcStore implements TaskStore {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    public TaskJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    @Override
    @Transactional
    public TaskRecord create(
            UUID orgId,
            UUID projectId,
            UUID teamId,
            String title,
            String description,
            TaskMode mode,
            RiskLevel riskLevel,
            boolean requiresApproval,
            String createdBy
    ) {
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        jdbcTemplate.update(
                """
                insert into tasks(id, org_id, project_id, team_id, title, description, mode, status, risk_level, requires_approval, created_by, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                id,
                orgId,
                projectId,
                teamId,
                title,
                description,
                mode.name(),
                TaskStatus.NEW.name(),
                riskLevel.name(),
                requiresApproval,
                createdBy,
                Timestamp.from(now),
                Timestamp.from(now)
        );
        return find(id);
    }

    @Override
    @Transactional
    public TaskRecord updateStatus(UUID taskId, TaskStatus status, String actor) {
        jdbcTemplate.update(
                "update tasks set status = ?, updated_at = now() where id = ?",
                status.name(),
                taskId
        );
        return find(taskId);
    }

    @Override
    @Transactional
    public TaskRecord assignAgent(UUID taskId, UUID agentId, String actor) {
        jdbcTemplate.update(
                "update tasks set assignee_agent_id = ?, updated_at = now() where id = ?",
                agentId,
                taskId
        );
        return find(taskId);
    }

    @Override
    public TaskRecord find(UUID taskId) {
        List<TaskRecord> rows = jdbcTemplate.query(
                """
                select id, org_id, project_id, team_id, title, description, mode, status, risk_level,
                       requires_approval, assignee_agent_id, created_by, created_at, updated_at
                from tasks
                where id = ?
                """,
                this::mapTask,
                taskId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public List<TaskRecord> list(UUID orgId, UUID teamId, List<TaskStatus> statuses) {
        StringBuilder sql = new StringBuilder(
                """
                select id, org_id, project_id, team_id, title, description, mode, status, risk_level,
                       requires_approval, assignee_agent_id, created_by, created_at, updated_at
                from tasks
                where org_id = :orgId
                """
        );
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("orgId", orgId);
        if (teamId != null) {
            sql.append(" and team_id = :teamId");
            params.addValue("teamId", teamId);
        }
        if (statuses != null && !statuses.isEmpty()) {
            List<String> values = new ArrayList<>(statuses.size());
            for (TaskStatus status : statuses) {
                values.add(status.name());
            }
            sql.append(" and status in (:statuses)");
            params.addValue("statuses", values);
        }
        sql.append(" order by created_at desc");
        return namedJdbcTemplate.query(sql.toString(), params, this::mapTask);
    }

    private TaskRecord mapTask(ResultSet rs, int rowNum) throws SQLException {
        return new TaskRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("org_id")),
                UUID.fromString(rs.getString("project_id")),
                UUID.fromString(rs.getString("team_id")),
                rs.getString("title"),
                rs.getString("description"),
                TaskMode.valueOf(rs.getString("mode")),
                TaskStatus.valueOf(rs.getString("status")),
                RiskLevel.valueOf(rs.getString("risk_level")),
                rs.getBoolean("requires_approval"),
                optionalUuid(rs.getString("assignee_agent_id")),
                rs.getString("created_by"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private static UUID optionalUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return UUID.fromString(value);
    }
}
