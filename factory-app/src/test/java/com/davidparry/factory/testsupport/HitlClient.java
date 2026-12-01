package com.davidparry.factory.testsupport;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The request page's two calls on the HITL API, made as the page makes them, on the application's port. */
public final class HitlClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private final String request;

    public HitlClient(int port) {
        this.request = "http://localhost:" + port + "/api/hitl/request";
    }

    /** The token a link carries in its fragment, which the page sends as its bearer token. */
    public static String token(String link) {
        int fragment = link.indexOf('#');
        if (fragment < 0 || fragment == link.length() - 1) {
            throw new IllegalArgumentException("A request link carries its token after '#': " + link);
        }
        return link.substring(fragment + 1);
    }

    /** What the page shows for the request {@code token} opens. */
    public Reply open(String token) {
        return send(HttpRequest.newBuilder(URI.create(this.request)).GET()
                .header("Authorization", "Bearer " + token));
    }

    /** Sends {@code answer}, a JSON object, as the request's answer under {@code key}. */
    public Reply answer(String token, String key, String answer) {
        return send(HttpRequest.newBuilder(URI.create(this.request + "/answer"))
                .POST(HttpRequest.BodyPublishers.ofString(answer))
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", key)
                .header("Content-Type", "application/json"));
    }

    private Reply send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = this.http.send(request.timeout(TIMEOUT).build(),
                    HttpResponse.BodyHandlers.ofString());
            return new Reply(response.statusCode(), JSON.readTree(response.body()),
                    response.headers().firstValue("Cache-Control"));
        }
        catch (IOException ex) {
            throw new IllegalStateException("The HITL API did not answer: " + ex.getMessage(), ex);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for the HITL API", ex);
        }
    }

    /** A response: its status, its JSON body, and how it may be cached. */
    public record Reply(int status, JsonNode body, Optional<String> cacheControl) {

        /** The {@code code} a problem detail names, or empty for a view. */
        public String code() {
            return this.body.path("code").asString();
        }
    }
}
