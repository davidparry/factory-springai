package com.davidparry.factory.adapter.human;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * An Entra app's client-credentials tokens, one per scope, kept until a minute before they expire.
 * The client secret is resolved by name at startup; neither it nor a token is ever logged.
 */
final class EntraTokens {

    static final String AUTHORITY = "https://login.microsoftonline.com";

    private static final long EARLY_MILLIS = 60_000;

    private final URI endpoint;

    private final String clientId;

    private final String clientSecret;

    private final HttpSend http;

    private final Clock clock;

    private final Map<String, Token> tokens = new ConcurrentHashMap<>();

    EntraTokens(String authority, String tenantId, String clientId, String clientSecret, HttpSend http, Clock clock) {
        this.endpoint = URI.create(Objects.requireNonNull(authority, "authority").replaceAll("/+$", "") + "/"
                + URLEncoder.encode(Objects.requireNonNull(tenantId, "tenantId"), StandardCharsets.UTF_8)
                + "/oauth2/v2.0/token");
        this.clientId = Objects.requireNonNull(clientId, "clientId");
        this.clientSecret = Objects.requireNonNull(clientSecret, "clientSecret");
        this.http = Objects.requireNonNull(http, "http");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** A token for {@code scope}; empty when Entra did not issue one. */
    Optional<String> token(String scope) {
        Token held = this.tokens.get(scope);
        if (held != null && this.clock.millis() < held.expiresAtMillis()) {
            return Optional.of(held.value());
        }
        String form = "grant_type=client_credentials&client_id=" + encode(this.clientId) + "&client_secret="
                + encode(this.clientSecret) + "&scope=" + encode(scope);
        try {
            Optional<String> body = this.http.postForm(this.endpoint, form);
            if (body.isEmpty()) {
                return Optional.empty();
            }
            JsonNode reply = JsonSchemas.JSON.readTree(body.get());
            String value = reply.path("access_token").asString("");
            if (value.isEmpty()) {
                return Optional.empty();
            }
            long lifetime = reply.path("expires_in").asLong(0) * 1000;
            this.tokens.put(scope, new Token(value, this.clock.millis() + Math.max(0, lifetime - EARLY_MILLIS)));
            return Optional.of(value);
        }
        catch (JacksonException | IOException ex) {
            return Optional.empty();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    record Token(String value, long expiresAtMillis) {

        @Override
        public String toString() {
            return "Token[expiresAtMillis=" + this.expiresAtMillis + "]";
        }
    }
}
