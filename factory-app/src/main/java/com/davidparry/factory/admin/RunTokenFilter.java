package com.davidparry.factory.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.env.Environment;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Requires {@code factory.runs.token} as a bearer token on {@code /api/runs}. An empty token leaves
 * the API open. The token is compared without early return so its length is not revealed.
 */
public class RunTokenFilter extends OncePerRequestFilter {

    private final String token;

    public RunTokenFilter(Environment environment) {
        this.token = environment.getProperty("factory.runs.token", "");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/runs");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, java.io.IOException {
        if (this.token.isBlank() || matches(request.getHeader("Authorization"))) {
            chain.doFilter(request, response);
            return;
        }
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private boolean matches(String header) {
        String presented = header == null || !header.startsWith("Bearer ") ? "" : header.substring("Bearer ".length());
        return MessageDigest.isEqual(presented.getBytes(StandardCharsets.UTF_8),
                this.token.getBytes(StandardCharsets.UTF_8));
    }
}
