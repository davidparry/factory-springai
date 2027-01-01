package com.davidparry.factory.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Requires an admin token as a bearer token on {@code /api/admin}, and names the person it stands
 * for on the request, so a decision or an override records who sent it. Each name under
 * {@code factory.admin.people} has a token of its own; {@code factory.admin.token}, when set, stands
 * for {@value #SHARED}. With neither, which the local profile ships, the API is open and names
 * nobody. The presented token is compared with every token in full, so neither which one matched
 * nor a token's length is revealed. The path is the decoded, normalized one, so an encoded or
 * path-parameter form cannot skip the check.
 */
public class AdminTokenFilter extends OncePerRequestFilter {

    /** The request attribute that names the person whose token the request came with. */
    public static final String PERSON = AdminTokenFilter.class.getName() + ".person";

    /** Who {@code factory.admin.token} stands for. */
    static final String SHARED = "admin";

    /** Who an answer sent while the API is open is recorded as. */
    static final String OPEN = "local";

    private final Map<String, byte[]> tokens;

    public AdminTokenFilter(Environment environment) {
        this.tokens = new LinkedHashMap<>();
        tokens(environment).forEach((person, token) -> this.tokens.put(person, token.getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * Every admin token by the person it stands for. A blank token is refused, since it would match a
     * request that sends none, and so is a token two names share, since it could not say who sent it.
     */
    static Map<String, String> tokens(Environment environment) {
        Map<String, String> tokens = new LinkedHashMap<>();
        String shared = environment.getProperty("factory.admin.token", "");
        if (!shared.isBlank()) {
            tokens.put(SHARED, shared);
        }
        Binder.get(environment).bind("factory.admin.people", Bindable.mapOf(String.class, String.class))
                .orElse(Map.of()).forEach((person, token) -> {
                    if (!StringUtils.hasText(token)) {
                        throw new IllegalStateException("factory.admin.people." + person + " needs a token");
                    }
                    if (tokens.putIfAbsent(person.strip(), token) != null) {
                        throw new IllegalStateException("factory.admin.people names " + person + " twice");
                    }
                });
        Set<String> distinct = new HashSet<>(tokens.values());
        if (distinct.size() < tokens.size()) {
            throw new IllegalStateException("Each admin token must be different, so it names one person");
        }
        return tokens;
    }

    /** The person whose token the request came with; empty while the API is open. */
    public static Optional<String> person(HttpServletRequest request) {
        return Optional.ofNullable((String) request.getAttribute(PERSON));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return RequestPath.within(request).map(path -> !path.startsWith("/api/admin")).orElse(false);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, java.io.IOException {
        if (this.tokens.isEmpty()) {
            chain.doFilter(request, response);
            return;
        }
        Optional<String> person = matching(request.getHeader("Authorization"));
        if (person.isPresent()) {
            request.setAttribute(PERSON, person.get());
            chain.doFilter(request, response);
            return;
        }
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private Optional<String> matching(String header) {
        String presented = header == null || !header.startsWith("Bearer ") ? "" : header.substring("Bearer ".length());
        byte[] bytes = presented.getBytes(StandardCharsets.UTF_8);
        String matched = null;
        for (Map.Entry<String, byte[]> token : this.tokens.entrySet()) {
            if (MessageDigest.isEqual(bytes, token.getValue())) {
                matched = token.getKey();
            }
        }
        return Optional.ofNullable(matched);
    }

    /** The local profile is in effect when it is active, or when no profile was chosen. */
    public static boolean local(Environment environment) {
        String[] active = environment.getActiveProfiles();
        return active.length == 0 || Arrays.asList(active).contains("local");
    }
}
