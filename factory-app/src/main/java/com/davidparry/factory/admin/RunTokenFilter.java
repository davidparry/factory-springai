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
 * Requires {@code factory.runs.token} as a bearer token on {@code /api/runs}, on the intake's
 * {@code /api/intake} and on the A2A server's {@code /a2a}. An empty token leaves them open on the
 * local profile; outside it the process refuses to start without one. The agent card stays open,
 * since callers read it to learn that the token is needed. The token is compared without early
 * return so its length is not revealed. The path is the decoded, normalized one, so an encoded or
 * path-parameter form cannot skip the check.
 */
public class RunTokenFilter extends OncePerRequestFilter {

    private final String token;

    public RunTokenFilter(Environment environment) {
        this.token = environment.getProperty("factory.runs.token", "");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return RequestPath.within(request).map(path -> !(path.startsWith("/api/runs") || path.startsWith("/api/intake")
                || path.equals("/a2a") || path.startsWith("/a2a/"))).orElse(false);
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
