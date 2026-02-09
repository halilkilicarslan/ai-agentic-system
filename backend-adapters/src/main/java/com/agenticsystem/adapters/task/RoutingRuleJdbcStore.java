package com.agenticsystem.adapters.task;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public class RoutingRuleJdbcStore implements RoutingRuleStore {
    private final JdbcTemplate jdbcTemplate;

    public RoutingRuleJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void upsertRuleSet(UUID orgId, UUID teamId, String versionHash, String actor) {
        jdbcTemplate.update(
                """
                insert into routing_rule_sets(id, org_id, team_id, version_hash, created_by, created_at)
                values (gen_random_uuid(), ?, ?, ?, ?, now())
                on conflict (team_id, version_hash) do nothing
                """,
                orgId,
                teamId,
                versionHash,
                actor
        );
    }

    @Override
    public String currentRuleVersion(UUID orgId, UUID teamId) {
        List<String> rows = jdbcTemplate.query(
                """
                select version_hash
                from routing_rule_sets
                where org_id = ? and team_id = ?
                order by created_at desc
                limit 1
                """,
                (rs, rowNum) -> rs.getString("version_hash"),
                orgId,
                teamId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }
}
