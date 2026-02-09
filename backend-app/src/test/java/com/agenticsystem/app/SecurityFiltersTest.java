package com.agenticsystem.app;

import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.graphql.input.PqQueryInput;
import com.agenticsystem.app.graphql.input.PublishPqManifestInput;
import com.agenticsystem.app.security.GraphQlRateLimitFilter;
import com.agenticsystem.app.security.InternalMtlsFilter;
import com.agenticsystem.app.security.InternalRunnerJwtFilter;
import com.agenticsystem.app.security.PersistedQueryFilter;
import com.agenticsystem.app.service.PqRegistryService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityFiltersTest {

    @Test
    void shouldRejectInternalRequestWhenMtlsMissingAndNoEmulationAllowed() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getSecurity().setRequireMtlsForInternal(true);
        properties.getSecurity().setAllowMtlsHeaderEmulation(false);
        InternalMtlsFilter filter = new InternalMtlsFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/internal/v1/health/heartbeat");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());
    }

    @Test
    void shouldAllowInternalRequestWithSpiffeHeaderInEmulationMode() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getSecurity().setRequireMtlsForInternal(true);
        properties.getSecurity().setAllowMtlsHeaderEmulation(true);
        InternalMtlsFilter filter = new InternalMtlsFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/internal/v1/health/heartbeat");
        request.addHeader("X-Runner-Spiffe-Id", "spiffe://agentic/local/runner-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(200, response.getStatus());
    }

    @Test
    void shouldRejectInternalRequestWithInvalidSpiffeHeaderInEmulationMode() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getSecurity().setRequireMtlsForInternal(true);
        properties.getSecurity().setAllowMtlsHeaderEmulation(true);
        InternalMtlsFilter filter = new InternalMtlsFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/internal/v1/health/heartbeat");
        request.addHeader("X-Runner-Spiffe-Id", "runner-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());
    }

    @Test
    void shouldEnforceRunnerJwtClaimsOnInternalEndpoints() throws Exception {
        InternalRunnerJwtFilter filter = new InternalRunnerJwtFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/internal/v1/health/heartbeat");
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityContextHolder.clearContext();
        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(401, response.getStatus());

        Jwt invalidAud = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("runner-1")
                .claim("aud", List.of("other"))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(invalidAud));
        MockHttpServletResponse invalidResponse = new MockHttpServletResponse();
        filter.doFilter(request, invalidResponse, new MockFilterChain());
        assertEquals(403, invalidResponse.getStatus());

        Jwt valid = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("runner-1")
                .claim("aud", List.of("backend"))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(valid));
        MockHttpServletResponse validResponse = new MockHttpServletResponse();
        filter.doFilter(request, validResponse, new MockFilterChain());
        assertEquals(200, validResponse.getStatus());
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRejectRunnerJwtWhenSubjectMissing() throws Exception {
        InternalRunnerJwtFilter filter = new InternalRunnerJwtFilter();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/internal/v1/health/heartbeat");

        Jwt missingSub = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("aud", List.of("backend"))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(missingSub));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(403, response.getStatus());
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRejectUnknownPersistedQueryHash() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getGraphql().setRequirePersistedQueries(true);
        PqRegistryService pqRegistryService = new PqRegistryService(providerOf(null), new SimpleMeterRegistry());
        pqRegistryService.publish(new PublishPqManifestInput(
                "1.0.0",
                1L,
                Instant.now(),
                "sig",
                "kid",
                List.of(new PqQueryInput("known", "hash-known", "query"))
        ), "test");

        PersistedQueryFilter filter = new PersistedQueryFilter(properties, pqRegistryService, new SimpleMeterRegistry());

        MockHttpServletRequest unknown = new MockHttpServletRequest("POST", "/graphql");
        unknown.addHeader("X-PQ-Hash", "hash-unknown");
        MockHttpServletResponse unknownResponse = new MockHttpServletResponse();
        filter.doFilter(unknown, unknownResponse, new MockFilterChain());
        assertEquals(400, unknownResponse.getStatus());

        MockHttpServletRequest known = new MockHttpServletRequest("POST", "/graphql");
        known.addHeader("X-PQ-Hash", "hash-known");
        MockHttpServletResponse knownResponse = new MockHttpServletResponse();
        filter.doFilter(known, knownResponse, new MockFilterChain());
        assertEquals(200, knownResponse.getStatus());
    }

    @Test
    void shouldRejectMissingPersistedQueryHashWhenRequired() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getGraphql().setRequirePersistedQueries(true);
        PqRegistryService pqRegistryService = new PqRegistryService(providerOf(null), new SimpleMeterRegistry());
        PersistedQueryFilter filter = new PersistedQueryFilter(properties, pqRegistryService, new SimpleMeterRegistry());

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/graphql");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        assertEquals(400, response.getStatus());
    }

    @Test
    void shouldApplyGraphQlRateLimitAfterBurst() throws Exception {
        BackendProperties properties = new BackendProperties();
        properties.getGraphql().setUserRateLimitPerSecond(1);
        properties.getGraphql().setOrgRateLimitPerSecond(1);
        GraphQlRateLimitFilter filter = new GraphQlRateLimitFilter(properties);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/graphql");
        request.addHeader("X-Org-Id", "org-a");
        request.addHeader("X-User-Id", "user-a");

        for (int i = 0; i < 20; i++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse blocked = new MockHttpServletResponse();
        filter.doFilter(request, blocked, new MockFilterChain());
        assertEquals(429, blocked.getStatus());
    }

    private static <T> ObjectProvider<T> providerOf(T value) {
        return new ObjectProvider<>() {
            @Override
            public T getObject(Object... args) {
                return value;
            }

            @Override
            public T getIfAvailable() {
                return value;
            }

            @Override
            public T getIfUnique() {
                return value;
            }

            @Override
            public T getObject() {
                return value;
            }
        };
    }
}
