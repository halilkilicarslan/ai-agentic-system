package com.agenticsystem.app.config;

import com.agenticsystem.adapters.pq.TenantSessionConfigurer;
import com.agenticsystem.app.security.CorrelationIdFilter;
import com.agenticsystem.app.security.GraphQlRateLimitFilter;
import com.agenticsystem.app.security.InternalMtlsFilter;
import com.agenticsystem.app.security.InternalRunnerJwtFilter;
import com.agenticsystem.app.security.PersistedQueryFilter;
import com.agenticsystem.app.security.TenantContextFilter;
import com.agenticsystem.app.service.PqRegistryService;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.core.convert.converter.Converter;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            BackendProperties properties,
            CorrelationIdFilter correlationIdFilter,
            TenantSessionConfigurer tenantSessionConfigurer,
            PqRegistryService pqRegistryService,
            MeterRegistry meterRegistry
    ) throws Exception {
        GraphQlRateLimitFilter rateLimitFilter = new GraphQlRateLimitFilter(properties);
        PersistedQueryFilter persistedQueryFilter = new PersistedQueryFilter(properties, pqRegistryService, meterRegistry);
        InternalMtlsFilter internalMtlsFilter = new InternalMtlsFilter(properties);
        InternalRunnerJwtFilter internalRunnerJwtFilter = new InternalRunnerJwtFilter();
        TenantContextFilter tenantContextFilter = new TenantContextFilter(tenantSessionConfigurer);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/graphql", "/internal/**", "/actuator/prometheus").authenticated()
                        .anyRequest().permitAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt
                        .decoder(jwtDecoder(properties))
                        .jwtAuthenticationConverter(jwtAuthenticationConverter())));

        http.addFilterBefore(correlationIdFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterAfter(tenantContextFilter, CorrelationIdFilter.class);
        http.addFilterAfter(rateLimitFilter, TenantContextFilter.class);
        http.addFilterAfter(persistedQueryFilter, GraphQlRateLimitFilter.class);
        http.addFilterBefore(internalMtlsFilter, BearerTokenAuthenticationFilter.class);
        http.addFilterAfter(internalRunnerJwtFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(BackendProperties properties) {
        byte[] secret = properties.getSecurity().getJwtSecret().getBytes(StandardCharsets.UTF_8);
        SecretKeySpec secretKeySpec = new SecretKeySpec(secret, "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(secretKeySpec)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter grantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        grantedAuthoritiesConverter.setAuthoritiesClaimName("roles");
        grantedAuthoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(grantedAuthoritiesConverter);
        return converter;
    }
}
