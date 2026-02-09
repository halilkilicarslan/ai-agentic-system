package com.agenticsystem.app.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collection;

public class InternalRunnerJwtFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "runner JWT required");
            return;
        }

        Collection<String> aud = jwtAuth.getToken().getAudience();
        String sub = jwtAuth.getToken().getSubject();
        if (aud == null || !aud.contains("backend") || sub == null || sub.isBlank()) {
            response.sendError(HttpStatus.FORBIDDEN.value(), "invalid runner token claims");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
