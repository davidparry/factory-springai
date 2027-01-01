package com.davidparry.factory.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.env.Environment;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Requires a bearer token on {@code /actuator/metrics} and {@code /actuator/prometheus} outside the
 * local profile. The token is {@code factory.metrics.token} when that is set, or an admin token.
 * Health and info stay open. On the local profile the endpoints stay open, as they ship.
 */
public class MetricsTokenFilter extends OncePerRequestFilter {

    private final boolean open;

    private final List<byte[]> tokens;

    public MetricsTokenFilter(Environment environment) {
        this.open = AdminTokenFilter.local(environment);
        List<byte[]> tokens = new ArrayList<>();
        String metrics = environment.getProperty("factory.metrics.token", "");
        if (!metrics.isBlank()) {
            tokens.add(metrics.getBytes(StandardCharsets.UTF_8));
        }
        AdminTokenFilter.tokens(environment).values()
                .forEach(token -> tokens.add(token.getBytes(StandardCharsets.UTF_8)));
        this.tokens = List.copyOf(tokens);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (this.open) {
            return true;
        }
        return RequestPath.within(request).map(path -> !metrics(path)).orElse(false);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, java.io.IOException {
        if (matches(request.getHeader("Authorization"))) {
            chain.doFilter(request, response);
            return;
        }
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private boolean matches(String header) {
        String presented = header == null || !header.startsWith("Bearer ") ? "" : header.substring("Bearer ".length());
        byte[] bytes = presented.getBytes(StandardCharsets.UTF_8);
        boolean matched = false;
        for (byte[] token : this.tokens) {
            if (MessageDigest.isEqual(bytes, token)) {
                matched = true;
            }
        }
        return matched;
    }

    private static boolean metrics(String path) {
        return RequestPath.atOrUnder(path, "/actuator/metrics") || RequestPath.atOrUnder(path, "/actuator/prometheus");
    }
}
