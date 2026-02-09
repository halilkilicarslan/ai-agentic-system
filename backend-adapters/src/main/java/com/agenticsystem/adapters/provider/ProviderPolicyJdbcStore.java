package com.agenticsystem.adapters.provider;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class ProviderPolicyJdbcStore implements ProviderPolicyStore {
    private final JdbcTemplate jdbcTemplate;

    public ProviderPolicyJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public ProviderPolicyUpdateResult upsertPolicyAndHealth(
            String provider,
            boolean allowed,
            String status,
            String updatedBy,
            String reason
    ) {
        jdbcTemplate.update(
                """
                insert into provider_policies(provider, allowed, status, updated_by, updated_at)
                values (?, ?, ?, ?, now())
                on conflict (provider) do update
                set allowed = excluded.allowed,
                    status = excluded.status,
                    updated_by = excluded.updated_by,
                    updated_at = now()
                """,
                provider,
                allowed,
                status,
                updatedBy
        );
        jdbcTemplate.update(
                """
                insert into provider_health(provider, status, reason, updated_at)
                values (?, ?, ?, now())
                on conflict (provider) do update
                set status = excluded.status,
                    reason = excluded.reason,
                    updated_at = now()
                """,
                provider,
                status,
                reason
        );
        jdbcTemplate.update(
                """
                insert into provider_policy_audit(provider, allowed, status, reason, updated_by, created_at)
                values (?, ?, ?, ?, ?, now())
                """,
                provider,
                allowed,
                status,
                reason,
                updatedBy
        );

        ProviderPolicyRecord policy = jdbcTemplate.queryForObject(
                """
                select provider, allowed, status, updated_at
                from provider_policies
                where provider = ?
                """,
                (rs, idx) -> new ProviderPolicyRecord(
                        rs.getString("provider"),
                        rs.getBoolean("allowed"),
                        rs.getString("status"),
                        rs.getTimestamp("updated_at").toInstant()
                ),
                provider
        );
        ProviderHealthRecord health = jdbcTemplate.queryForObject(
                """
                select provider, status, reason, updated_at
                from provider_health
                where provider = ?
                """,
                (rs, idx) -> new ProviderHealthRecord(
                        rs.getString("provider"),
                        rs.getString("status"),
                        rs.getString("reason"),
                        rs.getTimestamp("updated_at").toInstant()
                ),
                provider
        );
        return new ProviderPolicyUpdateResult(policy, health);
    }

    @Override
    public List<ProviderPolicyRecord> listPolicies() {
        return jdbcTemplate.query(
                """
                select provider, allowed, status, updated_at
                from provider_policies
                order by provider asc
                """,
                (rs, idx) -> new ProviderPolicyRecord(
                        rs.getString("provider"),
                        rs.getBoolean("allowed"),
                        rs.getString("status"),
                        rs.getTimestamp("updated_at").toInstant()
                )
        );
    }

    @Override
    public List<ProviderHealthRecord> listHealth() {
        return jdbcTemplate.query(
                """
                select provider, status, reason, updated_at
                from provider_health
                order by provider asc
                """,
                (rs, idx) -> new ProviderHealthRecord(
                        rs.getString("provider"),
                        rs.getString("status"),
                        rs.getString("reason"),
                        rs.getTimestamp("updated_at").toInstant()
                )
        );
    }
}
