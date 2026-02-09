package com.agenticsystem.adapters.execution;

import com.agenticsystem.domain.execution.ExecutionState;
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

public class ExecutionJdbcStore implements ExecutionStore {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    public ExecutionJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    @Override
    @Transactional
    public void createQueuedExecution(UUID executionId, UUID orgId, UUID projectId, long attemptFence, String actor) {
        Instant now = Instant.now();
        jdbcTemplate.update(
                """
                insert into executions(id, org_id, project_id, state, attempt_fence, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?)
                """,
                executionId,
                orgId,
                projectId,
                ExecutionState.QUEUED.name(),
                attemptFence,
                Timestamp.from(now),
                Timestamp.from(now)
        );

        jdbcTemplate.update(
                """
                insert into execution_attempts(id, execution_id, org_id, attempt_no, attempt_fence, state, created_at)
                values (?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                executionId,
                orgId,
                1,
                attemptFence,
                ExecutionState.QUEUED.name(),
                Timestamp.from(now)
        );

        jdbcTemplate.update(
                """
                insert into execution_state_events(execution_id, from_state, to_state, reason, actor, created_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                executionId,
                ExecutionState.CREATED.name(),
                ExecutionState.QUEUED.name(),
                "submit_execution",
                actor,
                Timestamp.from(now)
        );
    }

    @Override
    @Transactional
    public ExecutionRecord updateState(UUID executionId, ExecutionState nextState, String reason, String actor) {
        ExecutionRecord current = findById(executionId);
        if (current == null) {
            throw new IllegalArgumentException("Execution not found: " + executionId);
        }

        Instant now = Instant.now();
        jdbcTemplate.update(
                "update executions set state = ?, updated_at = ? where id = ?",
                nextState.name(),
                Timestamp.from(now),
                executionId
        );
        jdbcTemplate.update(
                """
                insert into execution_state_events(execution_id, from_state, to_state, reason, actor, created_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                executionId,
                current.state().name(),
                nextState.name(),
                reason,
                actor,
                Timestamp.from(now)
        );

        return new ExecutionRecord(
                current.id(),
                current.orgId(),
                current.projectId(),
                nextState,
                current.attemptFence(),
                current.createdAt(),
                now
        );
    }

    @Override
    @Transactional
    public void upsertLegalHold(UUID executionId, String reason, String actor) {
        UUID orgId = jdbcTemplate.queryForObject(
                "select org_id from executions where id = ?",
                UUID.class,
                executionId
        );
        if (orgId == null) {
            throw new IllegalArgumentException("Execution not found: " + executionId);
        }

        jdbcTemplate.update("update executions set preserve = true, updated_at = now() where id = ?", executionId);
        jdbcTemplate.update(
                """
                insert into legal_holds(execution_id, org_id, reason, status, created_by)
                values (?, ?, ?, 'HOLD_PENDING', ?)
                on conflict (execution_id) do update
                set reason = excluded.reason,
                    status = 'HOLD_PENDING',
                    created_by = excluded.created_by,
                    released_at = null
                """,
                executionId,
                orgId,
                reason,
                actor
        );
    }

    @Override
    @Transactional
    public void markLegalHoldReleased(UUID executionId) {
        jdbcTemplate.update(
                "update legal_holds set status = 'RELEASED', released_at = coalesce(released_at, now()) where execution_id = ?",
                executionId
        );
    }

    @Override
    public boolean canCleanupExecution(UUID executionId) {
        Integer lockedHolds = jdbcTemplate.queryForObject(
                "select count(*) from legal_holds where execution_id = ? and status <> 'RELEASED'",
                Integer.class,
                executionId
        );
        return lockedHolds == null || lockedHolds == 0;
    }

    @Override
    public ExecutionRecord findById(UUID executionId) {
        List<ExecutionRecord> rows = jdbcTemplate.query(
                """
                select id, org_id, project_id, state, attempt_fence, created_at, updated_at
                from executions
                where id = ?
                """,
                this::mapExecutionRecord,
                executionId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public List<ExecutionAttemptRecord> listAttempts(UUID executionId) {
        return jdbcTemplate.query(
                """
                select id, execution_id, attempt_no, attempt_fence, state, created_at
                from execution_attempts
                where execution_id = ?
                order by attempt_no desc
                """,
                this::mapExecutionAttemptRecord,
                executionId
        );
    }

    @Override
    public ExecutionPageResult list(
            UUID orgId,
            UUID projectId,
            List<ExecutionState> states,
            int page,
            int size
    ) {
        StringBuilder where = new StringBuilder(" where 1=1 ");
        MapSqlParameterSource params = new MapSqlParameterSource();
        applyFilters(where, params, orgId, projectId, states);

        Integer total = namedJdbcTemplate.queryForObject(
                "select count(*) from executions" + where,
                params,
                Integer.class
        );
        int safeTotal = total == null ? 0 : total;

        params.addValue("limit", size);
        params.addValue("offset", Math.max(page, 0) * Math.max(size, 1));

        List<ExecutionRecord> items = namedJdbcTemplate.query(
                """
                select id, org_id, project_id, state, attempt_fence, created_at, updated_at
                from executions
                """
                        + where + " order by created_at desc limit :limit offset :offset",
                params,
                this::mapExecutionRecord
        );
        return new ExecutionPageResult(items, safeTotal);
    }

    private static void applyFilters(
            StringBuilder where,
            MapSqlParameterSource params,
            UUID orgId,
            UUID projectId,
            List<ExecutionState> states
    ) {
        if (orgId != null) {
            where.append(" and org_id = :orgId");
            params.addValue("orgId", orgId);
        }
        if (projectId != null) {
            where.append(" and project_id = :projectId");
            params.addValue("projectId", projectId);
        }
        if (states != null && !states.isEmpty()) {
            List<String> names = new ArrayList<>(states.size());
            for (ExecutionState state : states) {
                names.add(state.name());
            }
            where.append(" and state in (:states)");
            params.addValue("states", names);
        }
    }

    private ExecutionRecord mapExecutionRecord(ResultSet rs, int rowNum) throws SQLException {
        return new ExecutionRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("org_id")),
                UUID.fromString(rs.getString("project_id")),
                ExecutionState.valueOf(rs.getString("state")),
                rs.getLong("attempt_fence"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private ExecutionAttemptRecord mapExecutionAttemptRecord(ResultSet rs, int rowNum) throws SQLException {
        return new ExecutionAttemptRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("execution_id")),
                rs.getInt("attempt_no"),
                rs.getLong("attempt_fence"),
                ExecutionState.valueOf(rs.getString("state")),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}
