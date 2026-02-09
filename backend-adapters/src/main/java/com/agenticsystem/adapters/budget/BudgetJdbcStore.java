package com.agenticsystem.adapters.budget;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class BudgetJdbcStore implements BudgetStore {
    private final JdbcTemplate jdbcTemplate;

    public BudgetJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void upsertReservation(UUID orgId, UUID executionId, long tokenBudget, Instant expiresAt) {
        jdbcTemplate.update(
                """
                insert into budget_reservations(org_id, execution_id, token_budget, expires_at)
                values (?, ?, ?, ?)
                on conflict (execution_id) do update
                set org_id = excluded.org_id,
                    token_budget = excluded.token_budget,
                    expires_at = excluded.expires_at
                """,
                orgId,
                executionId,
                tokenBudget,
                Timestamp.from(expiresAt)
        );
    }

    @Override
    @Transactional
    public void deleteReservation(UUID executionId) {
        jdbcTemplate.update("delete from budget_reservations where execution_id = ?", executionId);
    }

    @Override
    public int countActiveReservations(UUID orgId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from budget_reservations where org_id = ? and expires_at > now()",
                Integer.class,
                orgId
        );
        return count == null ? 0 : count;
    }

    @Override
    public int countGlobalActiveReservations() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from budget_reservations where expires_at > now()",
                Integer.class
        );
        return count == null ? 0 : count;
    }

    @Override
    public long sumReservedBudget(UUID orgId) {
        Long sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(token_budget), 0) from budget_reservations where org_id = ? and expires_at > now()",
                Long.class,
                orgId
        );
        return sum == null ? 0L : sum;
    }

    @Override
    public long sumActualUsageMicros(UUID orgId) {
        Long sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(cost_micros), 0) from usage_ledger where org_id = ?",
                Long.class,
                orgId
        );
        return sum == null ? 0L : sum;
    }

    @Override
    public List<UUID> listOrgIdsWithBudgetData() {
        return jdbcTemplate.query(
                """
                select distinct org_id from budget_reservations
                union
                select distinct org_id from usage_ledger
                """,
                (rs, idx) -> UUID.fromString(rs.getString("org_id"))
        );
    }

    @Override
    @Transactional
    public void insertAdjustment(UUID orgId, String adjustmentType, String reasonCode, long amountMicros) {
        jdbcTemplate.update(
                """
                insert into usage_adjustments(org_id, adjustment_type, reason_code, amount_micros)
                values (?, ?, ?, ?)
                """,
                orgId,
                adjustmentType,
                reasonCode,
                amountMicros
        );
    }

    @Override
    public boolean tryAdvisoryLock(long lockKey) {
        Boolean acquired = jdbcTemplate.queryForObject("select pg_try_advisory_lock(?)", Boolean.class, lockKey);
        return acquired != null && acquired;
    }

    @Override
    public void releaseAdvisoryLock(long lockKey) {
        jdbcTemplate.queryForObject("select pg_advisory_unlock(?)", Boolean.class, lockKey);
    }
}
