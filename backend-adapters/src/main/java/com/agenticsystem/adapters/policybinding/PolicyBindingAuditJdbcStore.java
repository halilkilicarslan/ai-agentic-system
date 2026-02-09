package com.agenticsystem.adapters.policybinding;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

public class PolicyBindingAuditJdbcStore implements PolicyBindingAuditStore {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public PolicyBindingAuditJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void append(UUID orgId, UUID taskId, int stepNo, String effectiveModel, long effectiveBudget, List<String> toolAllowlist) {
        jdbcTemplate.update(
                """
                insert into policy_binding_audit(id, org_id, task_id, step_no, effective_model, effective_budget, tool_allowlist, created_at)
                values (gen_random_uuid(), ?, ?, ?, ?, ?, cast(? as jsonb), now())
                """,
                orgId,
                taskId,
                stepNo,
                effectiveModel,
                effectiveBudget,
                toJson(toolAllowlist)
        );
    }

    private String toJson(List<String> value) {
        try {
            return objectMapper.writeValueAsString(value == null ? List.of() : value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize policy binding allowlist", ex);
        }
    }
}
