package com.agenticsystem.adapters.agent;

import com.agenticsystem.orchestration.model.AgentType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class AgentJdbcStore implements AgentStore {
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbcTemplate;
    private final ObjectMapper objectMapper;

    public AgentJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public AgentRecord create(
            UUID orgId,
            UUID teamId,
            String name,
            AgentType agentType,
            String modelProfile,
            List<String> toolAllowlist,
            boolean active,
            String actor
    ) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                """
                insert into agents(id, org_id, team_id, name, agent_type, model_profile, tool_allowlist, active, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, cast(? as jsonb), ?, now(), now())
                """,
                id,
                orgId,
                teamId,
                name,
                agentType.name(),
                modelProfile,
                toJson(toolAllowlist),
                active
        );
        return find(id);
    }

    @Override
    @Transactional
    public AgentRecord update(
            UUID agentId,
            String name,
            String modelProfile,
            List<String> toolAllowlist,
            Boolean active,
            String actor
    ) {
        AgentRecord current = find(agentId);
        if (current == null) {
            throw new IllegalArgumentException("Agent not found: " + agentId);
        }

        String nextName = name == null || name.isBlank() ? current.name() : name;
        String nextModel = modelProfile == null || modelProfile.isBlank() ? current.modelProfile() : modelProfile;
        List<String> nextAllowlist = toolAllowlist == null ? current.toolAllowlist() : toolAllowlist;
        boolean nextActive = active == null ? current.active() : active;

        jdbcTemplate.update(
                """
                update agents
                set name = ?, model_profile = ?, tool_allowlist = cast(? as jsonb), active = ?, updated_at = now()
                where id = ?
                """,
                nextName,
                nextModel,
                toJson(nextAllowlist),
                nextActive,
                agentId
        );
        return find(agentId);
    }

    @Override
    public AgentRecord find(UUID agentId) {
        List<AgentRecord> rows = jdbcTemplate.query(
                """
                select id, org_id, team_id, name, agent_type, model_profile, tool_allowlist, active, created_at, updated_at
                from agents
                where id = ?
                """,
                this::mapAgent,
                agentId
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public List<AgentRecord> list(UUID orgId, UUID teamId) {
        StringBuilder sql = new StringBuilder(
                "select id, org_id, team_id, name, agent_type, model_profile, tool_allowlist, active, created_at, updated_at from agents where org_id = :orgId"
        );
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("orgId", orgId);
        if (teamId != null) {
            sql.append(" and team_id = :teamId");
            params.addValue("teamId", teamId);
        }
        sql.append(" order by created_at desc");
        return namedJdbcTemplate.query(sql.toString(), params, this::mapAgent);
    }

    private AgentRecord mapAgent(ResultSet rs, int rowNum) throws SQLException {
        return new AgentRecord(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("org_id")),
                UUID.fromString(rs.getString("team_id")),
                rs.getString("name"),
                AgentType.valueOf(rs.getString("agent_type")),
                rs.getString("model_profile"),
                parseAllowlist(rs.getString("tool_allowlist")),
                rs.getBoolean("active"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    }

    private List<String> parseAllowlist(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, STRING_LIST);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse tool allowlist", ex);
        }
    }

    private String toJson(List<String> value) {
        try {
            return objectMapper.writeValueAsString(value == null ? List.of() : value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize tool allowlist", ex);
        }
    }
}
