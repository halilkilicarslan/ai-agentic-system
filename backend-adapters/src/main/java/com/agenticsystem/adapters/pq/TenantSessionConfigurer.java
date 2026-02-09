package com.agenticsystem.adapters.pq;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

public class TenantSessionConfigurer {
    private final JdbcTemplate jdbcTemplate;

    public TenantSessionConfigurer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void setTenant(UUID orgId) {
        jdbcTemplate.queryForObject(
                "select set_config('app.current_org_id', ?, false)",
                String.class,
                orgId.toString()
        );
    }
}
