package com.agenticsystem.adapters.forensics;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public class ForensicsJdbcStore implements ForensicsStore {
    private final JdbcTemplate jdbcTemplate;

    public ForensicsJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void upsertPreservedSnapshot(UUID executionId, String wormPath, String checksum) {
        UUID orgId = jdbcTemplate.queryForObject(
                "select org_id from executions where id = ?",
                UUID.class,
                executionId
        );
        if (orgId == null) {
            throw new IllegalArgumentException("Execution not found for preserve callback: " + executionId);
        }

        jdbcTemplate.update(
                """
                insert into preserved_snapshots(execution_id, org_id, worm_path, checksum, status, created_at)
                values (?, ?, ?, ?, 'PRESERVED', now())
                on conflict (execution_id, checksum) do update
                set worm_path = excluded.worm_path,
                    status = 'PRESERVED'
                """,
                executionId,
                orgId,
                wormPath,
                checksum
        );
    }

    @Override
    public ForensicsSnapshotRecord findLatestByExecutionId(UUID executionId) {
        List<ForensicsSnapshotRecord> rows = jdbcTemplate.query(
                """
                select execution_id, org_id, worm_path, checksum, status, created_at
                from preserved_snapshots
                where execution_id = ?
                order by created_at desc
                limit 1
                """,
                (rs, idx) -> new ForensicsSnapshotRecord(
                        UUID.fromString(rs.getString("execution_id")),
                        UUID.fromString(rs.getString("org_id")),
                        rs.getString("worm_path"),
                        rs.getString("checksum"),
                        rs.getString("status"),
                        rs.getTimestamp("created_at").toInstant()
                ),
                executionId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    @Transactional
    public void recordAccess(UUID executionId, UUID orgId, String actor, String details) {
        jdbcTemplate.update(
                """
                insert into audit_chain_events(execution_id, org_id, event_type, hash, prev_hash, signature, kid, created_at)
                values (?, ?, 'FORENSICS_ACCESS', ?, null, ?, ?, now())
                """,
                executionId,
                orgId,
                "forensics-access:" + actor,
                details == null ? "n/a" : details,
                "local-kid"
        );
    }
}
