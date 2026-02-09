package com.agenticsystem.app.security;

import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.service.PqRegistryService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class PersistedQueryFilter extends OncePerRequestFilter {
    private final BackendProperties properties;
    private final PqRegistryService pqRegistryService;
    private final Counter unknownHashCounter;

    public PersistedQueryFilter(BackendProperties properties, PqRegistryService pqRegistryService, MeterRegistry meterRegistry) {
        this.properties = properties;
        this.pqRegistryService = pqRegistryService;
        this.unknownHashCounter = Counter.builder("pq_unknown_hash_count").register(meterRegistry);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"/graphql".equals(request.getRequestURI()) || !properties.getGraphql().isRequirePersistedQueries()) {
            return true;
        }
        return !"POST".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String hash = request.getHeader("X-PQ-Hash");
        if (hash == null || hash.isBlank()) {
            response.sendError(HttpStatus.BAD_REQUEST.value(), "persisted query hash required");
            return;
        }

        if (!pqRegistryService.isKnownHash(hash)) {
            unknownHashCounter.increment();
            response.sendError(HttpStatus.BAD_REQUEST.value(), "unknown persisted query hash");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
