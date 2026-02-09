package com.agenticsystem.app.security;

import com.agenticsystem.app.config.BackendProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class GraphQlRateLimitFilter extends OncePerRequestFilter {
    private static final int WINDOW_SECONDS = 10;

    private final BackendProperties properties;
    private final Map<String, WindowCounter> userCounters = new ConcurrentHashMap<>();
    private final Map<String, WindowCounter> orgCounters = new ConcurrentHashMap<>();

    public GraphQlRateLimitFilter(BackendProperties properties) {
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"/graphql".equals(request.getRequestURI())) {
            return true;
        }
        return !"POST".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String orgId = valueOrDefault(request.getHeader("X-Org-Id"), "anonymous-org");
        String userId = valueOrDefault(request.getHeader("X-User-Id"), "anonymous-user");
        boolean mutation = "mutation".equalsIgnoreCase(request.getHeader("X-GraphQL-Operation-Type"));

        int userRate = mutation
                ? properties.getGraphql().getUserMutationRateLimitPerSecond()
                : properties.getGraphql().getUserRateLimitPerSecond();
        int orgRate = mutation
                ? properties.getGraphql().getOrgMutationRateLimitPerSecond()
                : properties.getGraphql().getOrgRateLimitPerSecond();

        int userLimitPerWindow = userRate * WINDOW_SECONDS * 2;
        int orgLimitPerWindow = orgRate * WINDOW_SECONDS * 2;

        if (!allow(userCounters, userId, userLimitPerWindow) || !allow(orgCounters, orgId, orgLimitPerWindow)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("rate limit exceeded");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean allow(Map<String, WindowCounter> counters, String key, int maxAllowed) {
        return counters.computeIfAbsent(key, value -> new WindowCounter()).allow(Instant.now(), maxAllowed);
    }

    private static String valueOrDefault(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }

    private static final class WindowCounter {
        private Instant windowStart = Instant.EPOCH;
        private int count = 0;

        synchronized boolean allow(Instant now, int maxAllowed) {
            if (windowStart.plusSeconds(WINDOW_SECONDS).isBefore(now)) {
                windowStart = now;
                count = 0;
            }
            count++;
            return count <= maxAllowed;
        }
    }
}
