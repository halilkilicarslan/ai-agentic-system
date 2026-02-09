package com.agenticsystem.app.security;

import com.agenticsystem.adapters.pq.TenantSessionConfigurer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

public class TenantContextFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(TenantContextFilter.class);

    private final TenantSessionConfigurer tenantSessionConfigurer;

    public TenantContextFilter(TenantSessionConfigurer tenantSessionConfigurer) {
        this.tenantSessionConfigurer = tenantSessionConfigurer;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String orgIdHeader = request.getHeader("X-Org-Id");
        if (orgIdHeader != null && !orgIdHeader.isBlank()) {
            try {
                tenantSessionConfigurer.setTenant(UUID.fromString(orgIdHeader));
            } catch (Exception ex) {
                log.warn("Failed to set tenant context for orgId={}: {}", orgIdHeader, ex.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }
}
