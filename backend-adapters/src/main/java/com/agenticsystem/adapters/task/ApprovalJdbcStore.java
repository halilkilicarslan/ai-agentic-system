package com.agenticsystem.adapters.task;

import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class ApprovalJdbcStore implements ApprovalStore {
    private final JdbcTemplate jdbcTemplate;

    public ApprovalJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public ApprovalDecisionRecord recordDecision(UUID orgId, UUID taskId, boolean approved, String reviewer, String reason) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into approval_decisions(id, org_id, task_id, approved, reviewer, reason, created_at)
                values (?, ?, ?, ?, ?, ?, now())
                """,
                id,
                orgId,
                taskId,
                approved,
                reviewer,
                reason
        );
        List<ApprovalDecisionRecord> rows = jdbcTemplate.query(
                """
                select id, org_id, task_id, approved, reviewer, reason, created_at
                from approval_decisions
                where id = ?
                """,
                this::mapDecision,
                id
        );
        if (rows.isEmpty()) {
            throw new IllegalStateException("Failed to persist approval decision");
        }
        return rows.get(0);
    }

    @Override
    public List<ApprovalDecisionRecord> listDecisions(UUID taskId) {
        return jdbcTemplate.query(
                """
                select id, org_id, task_id, approved, reviewer, reason, created_at
                from approval_decisions
                where task_id = ?
                order by created_at desc
                """,
                this::mapDecision,
                taskId
        );
    }

    private ApprovalDecisionRecord mapDecision(ResultSet rs, int rowNum) throws SQLException {
        return new ApprovalDecisionRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("org_id")),
                UUID.fromString(rs.getString("task_id")),
                rs.getBoolean("approved"),
                rs.getString("reviewer"),
                rs.getString("reason"),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
