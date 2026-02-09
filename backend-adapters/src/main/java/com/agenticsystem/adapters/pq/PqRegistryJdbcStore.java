package com.agenticsystem.adapters.pq;

import com.agenticsystem.domain.pq.PqManifest;
import com.agenticsystem.domain.pq.PqQueryRef;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PqRegistryJdbcStore implements PqRegistryStore {
    private final JdbcTemplate jdbcTemplate;

    public PqRegistryJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public UUID appendManifest(PqManifest manifest, String actor) {
        UUID setId = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into pq_registry_sets(id, build_id, schema_version, signature, kid, generated_at, is_active, created_by)
                values (?, ?, ?, ?, ?, ?, false, ?)
                """,
                setId,
                manifest.buildId(),
                manifest.schemaVersion(),
                manifest.signature(),
                manifest.kid(),
                Timestamp.from(manifest.generatedAt()),
                actor
        );

        for (PqQueryRef query : manifest.queries()) {
            jdbcTemplate.update(
                    """
                    insert into pq_registry_queries(set_id, query_name, query_hash, operation_type)
                    values (?, ?, ?, ?)
                    """,
                    setId,
                    query.name(),
                    query.hash(),
                    query.operationType()
            );
        }

        jdbcTemplate.update(
                """
                insert into pq_registry_audit(action, set_id, actor, details)
                values ('APPEND_MANIFEST', ?, ?, ?)
                """,
                setId,
                actor,
                "build_id=" + manifest.buildId()
        );

        return setId;
    }

    @Override
    @Transactional
    public void switchActive(UUID setId, Instant graceUntil, String actor, boolean rollbackAuthorized) {
        UUID previousActiveSetId = jdbcTemplate.query(
                """
                select id
                from pq_registry_sets
                where is_active = true
                limit 1
                """,
                (rs, idx) -> UUID.fromString(rs.getString("id"))
        ).stream().findFirst().orElse(null);

        jdbcTemplate.update("update pq_registry_sets set is_active = false where is_active = true");
        jdbcTemplate.update(
                "update pq_registry_sets set is_active = true, grace_until = ?, grace_previous_set_id = ? where id = ?",
                graceUntil == null ? null : Timestamp.from(graceUntil),
                graceUntil == null ? null : previousActiveSetId,
                setId
        );
        jdbcTemplate.update(
                """
                insert into pq_registry_audit(action, set_id, actor, details)
                values ('SWITCH_ACTIVE_SET', ?, ?, ?)
                """,
                setId,
                actor,
                "rollback_authorized=" + rollbackAuthorized
        );
    }

    @Override
    public PqRegistrySnapshot loadActiveSnapshot() {
        List<PqRegistrySnapshot> rows = jdbcTemplate.query(
                """
                select id, build_id, grace_until, grace_previous_set_id
                from pq_registry_sets
                where is_active = true
                limit 1
                """,
                (rs, idx) -> new PqRegistrySnapshot(
                        UUID.fromString(rs.getString("id")),
                        rs.getLong("build_id"),
                        rs.getTimestamp("grace_until") == null ? null : rs.getTimestamp("grace_until").toInstant(),
                        Set.of(),
                        rs.getString("grace_previous_set_id") == null ? Set.of() : loadHashesBySetId(
                                UUID.fromString(rs.getString("grace_previous_set_id"))
                        )
                )
        );

        if (rows.isEmpty()) {
            return null;
        }

        PqRegistrySnapshot row = rows.get(0);
        Set<String> hashes = loadHashesBySetId(row.activeSetId());
        return new PqRegistrySnapshot(row.activeSetId(), row.activeBuildId(), row.graceUntil(), hashes, row.graceHashes());
    }

    @Override
    public PqManifestSet loadManifestSet(UUID setId) {
        List<PqManifestSet> rows = jdbcTemplate.query(
                """
                select id, build_id
                from pq_registry_sets
                where id = ?
                limit 1
                """,
                (rs, idx) -> new PqManifestSet(
                        UUID.fromString(rs.getString("id")),
                        rs.getLong("build_id"),
                        Set.of()
                ),
                setId
        );
        if (rows.isEmpty()) {
            return null;
        }
        PqManifestSet row = rows.get(0);
        Set<String> hashes = new HashSet<>(jdbcTemplate.query(
                "select query_hash from pq_registry_queries where set_id = ?",
                (rs, idx) -> rs.getString("query_hash"),
                setId
        ));
        return new PqManifestSet(row.setId(), row.buildId(), hashes);
    }

    private Set<String> loadHashesBySetId(UUID setId) {
        return new HashSet<>(jdbcTemplate.query(
                "select query_hash from pq_registry_queries where set_id = ?",
                (rs, idx) -> rs.getString("query_hash"),
                setId
        ));
    }
}
