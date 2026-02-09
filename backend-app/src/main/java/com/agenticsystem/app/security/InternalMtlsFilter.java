package com.agenticsystem.app.security;

import com.agenticsystem.app.config.BackendProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.List;

public class InternalMtlsFilter extends OncePerRequestFilter {
    private static final String EMULATION_SPIFFE_HEADER = "X-Runner-Spiffe-Id";

    private final BackendProperties backendProperties;

    public InternalMtlsFilter(BackendProperties backendProperties) {
        this.backendProperties = backendProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (request.getRequestURI().startsWith("/internal/") && backendProperties.getSecurity().isRequireMtlsForInternal()) {
            Object certAttribute = request.getAttribute("jakarta.servlet.request.X509Certificate");
            if (!(certAttribute instanceof X509Certificate[] certs) || certs.length == 0) {
                if (backendProperties.getSecurity().isAllowMtlsHeaderEmulation()) {
                    String emulatedSpiffe = request.getHeader(EMULATION_SPIFFE_HEADER);
                    if (emulatedSpiffe != null && emulatedSpiffe.startsWith("spiffe://")) {
                        filterChain.doFilter(request, response);
                        return;
                    }
                }
                response.sendError(HttpStatus.UNAUTHORIZED.value(), "mTLS client certificate required");
                return;
            }
            if (!containsSpiffeIdentity(certs[0])) {
                response.sendError(HttpStatus.UNAUTHORIZED.value(), "SPIFFE identity is required");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private static boolean containsSpiffeIdentity(X509Certificate certificate) {
        try {
            Collection<List<?>> sans = certificate.getSubjectAlternativeNames();
            if (sans == null) {
                return false;
            }
            for (List<?> san : sans) {
                if (san.size() < 2) {
                    continue;
                }
                Object type = san.get(0);
                Object value = san.get(1);
                if (type instanceof Integer sanType && sanType == 6 && value instanceof String uri && uri.startsWith("spiffe://")) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            return false;
        }
    }
}
