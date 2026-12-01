package com.davidparry.factory.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.env.Environment;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Requires {@code factory.admin.token} as a bearer token on {@code /api/admin}. An empty token,
 * which the local profile ships, leaves the API open. The token is compared without early return
 * so its length is not revealed.
 */
public class AdminTokenFilter extends OncePerRequestFilter {

    private final String token;

    public AdminTokenFilter(Environment environment) {
        this.token = environment.getProperty("factory.admin.token", "");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/api/admin");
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

    /** The local profile is in effect when it is active, or when no profile was chosen. */
    public static boolean local(Environment environment) {
        String[] active = environment.getActiveProfiles();
        return active.length == 0 || Arrays.asList(active).contains("local");
    }
}
