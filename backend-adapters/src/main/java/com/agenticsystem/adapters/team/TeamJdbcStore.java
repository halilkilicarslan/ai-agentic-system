package com.agenticsystem.adapters.team;

import com.agenticsystem.orchestration.model.RiskLevel;
import com.agenticsystem.orchestration.model.Role;
import com.agenticsystem.orchestration.model.TaskMode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class TeamJdbcStore implements TeamStore {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;

    public TeamJdbcStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    @Override
    @Transactional
    public TeamRecord create(UUID orgId, UUID projectId, String name, TaskMode defaultMode, RiskLevel riskLevel, String actor) {
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        jdbcTemplate.update(
                """
                insert into teams(id, org_id, project_id, name, default_mode, risk_level, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                id,
                orgId,
                projectId,
                name,
                defaultMode.name(),
                riskLevel.name(),
                Timestamp.from(now),
                Timestamp.from(now)
        );
        return find(id);
    }

    @Override
    @Transactional
    public TeamRecord update(UUID teamId, String name, TaskMode defaultMode, RiskLevel riskLevel, String actor) {
        TeamRecord current = find(teamId);
        if (current == null) {
            throw new IllegalArgumentException("Team not found: " + teamId);
        }

        String nextName = name == null || name.isBlank() ? current.name() : name;
        TaskMode nextMode = defaultMode == null ? current.defaultMode() : defaultMode;
        RiskLevel nextRisk = riskLevel == null ? current.riskLevel() : riskLevel;

        jdbcTemplate.update(
                """
                update teams
                set name = ?, default_mode = ?, risk_level = ?, updated_at = now()
                where id = ?
                """,
                nextName,
                nextMode.name(),
                nextRisk.name(),
                teamId
        );
        return find(teamId);
    }

    @Override
    public TeamRecord find(UUID teamId) {
        List<TeamRecord> rows = jdbcTemplate.query(
                """
                select id, org_id, project_id, name, default_mode, risk_level, created_at, updated_at
                from teams
                where id = ?
                """,
                this::mapTeam,
                teamId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public List<TeamRecord> list(UUID orgId, UUID projectId) {
        StringBuilder sql = new StringBuilder(
                "select id, org_id, project_id, name, default_mode, risk_level, created_at, updated_at from teams where org_id = :orgId"
        );
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("orgId", orgId);
        if (projectId != null) {
            sql.append(" and project_id = :projectId");
            params.addValue("projectId", projectId);
        }
        sql.append(" order by created_at desc");
        return namedJdbcTemplate.query(sql.toString(), params, this::mapTeam);
    }

    @Override
    @Transactional
    public TeamRoleBindingRecord upsertRoleBinding(
            UUID orgId,
            UUID teamId,
            Role role,
            UUID primaryAgentId,
            UUID secondaryAgentId,
            String actor
    ) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into team_role_bindings(id, org_id, team_id, role, primary_agent_id, secondary_agent_id, updated_by, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, now())
                on conflict (team_id, role) do update
                set primary_agent_id = excluded.primary_agent_id,
                    secondary_agent_id = excluded.secondary_agent_id,
                    updated_by = excluded.updated_by,
                    updated_at = excluded.updated_at
                """,
                id,
                orgId,
                teamId,
                role.name(),
                primaryAgentId,
                secondaryAgentId,
                actor
        );

        List<TeamRoleBindingRecord> rows = jdbcTemplate.query(
                """
                select id, team_id, role, primary_agent_id, secondary_agent_id, updated_at
                from team_role_bindings
                where team_id = ? and role = ?
                """,
                this::mapRoleBinding,
                teamId,
                role.name()
        );
        if (rows.isEmpty()) {
            throw new IllegalStateException("Failed to persist role binding for team " + teamId + " role " + role);
        }
        return rows.get(0);
    }

    @Override
    public List<TeamRoleBindingRecord> listRoleBindings(UUID teamId) {
        return jdbcTemplate.query(
                """
                select id, team_id, role, primary_agent_id, secondary_agent_id, updated_at
                from team_role_bindings
                where team_id = ?
                order by role asc
                """,
                this::mapRoleBinding,
                teamId
        );
    }

    private TeamRecord mapTeam(ResultSet rs, int rowNum) throws SQLException {
        return new TeamRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("org_id")),
                UUID.fromString(rs.getString("project_id")),
                rs.getString("name"),
                TaskMode.valueOf(rs.getString("default_mode")),
                RiskLevel.valueOf(rs.getString("risk_level")),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private TeamRoleBindingRecord mapRoleBinding(ResultSet rs, int rowNum) throws SQLException {
        return new TeamRoleBindingRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("team_id")),
                Role.valueOf(rs.getString("role")),
                optionalUuid(rs.getString("primary_agent_id")),
                optionalUuid(rs.getString("secondary_agent_id")),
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
