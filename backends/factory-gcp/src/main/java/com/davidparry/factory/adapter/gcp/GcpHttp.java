package com.davidparry.factory.adapter.gcp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.auth.Credentials;

/**
 * One GCP REST API: an emulator, which serves every service on one endpoint without
 * authentication, or one of Google's own, where each call carries the credentials' authorization.
 * Callers send the service's path.
 */
public final class GcpHttp {

    public static final URI PUBSUB = URI.create("https://pubsub.googleapis.com");

    public static final URI STORAGE = URI.create("https://storage.googleapis.com");

    public static final URI SECRET_MANAGER = URI.create("https://secretmanager.googleapis.com");

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient http;

    private final String base;

    private final Credentials credentials;

    private final Duration timeout;

    GcpHttp(String base, Credentials credentials, Duration connectTimeout, Duration timeout) {
        if (base == null || base.isBlank()) {
            throw new IllegalArgumentException("A GCP API needs an endpoint");
        }
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        this.credentials = credentials;
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.http = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
    }

    /** Every service on one emulator endpoint, unauthenticated. */
    public static GcpHttp emulator(String endpoint) {
        return new GcpHttp(endpoint, null, CONNECT_TIMEOUT, REQUEST_TIMEOUT);
    }

    /** One of Google's services, each call authorized by the credentials. */
    public static GcpHttp google(URI service, Credentials credentials) {
        return new GcpHttp(service.toString(), Objects.requireNonNull(credentials, "credentials"), CONNECT_TIMEOUT,
                REQUEST_TIMEOUT);
    }

    /**
     * Sends {@code body} as JSON, or no body when it is null, and returns the answer whatever its
     * status.
     */
    public GcpResponse call(String method, String path, String body) {
        return exchange(method, path, body, body == null ? null : "application/json");
    }

    /** Sends {@code body} as raw {@code text/plain}, for a store that keeps the bytes as sent. */
    public GcpResponse media(String method, String path, String body) {
        return exchange(method, path, body, "text/plain");
    }

    /**
     * Fails on any answer outside 2xx except 409, already there, which counts as done, since every
     * create here is safe to repeat.
     */
    public void callOk(String method, String path, String body) {
        GcpResponse response = call(method, path, body);
        if (response.status() == 409) {
            return;
        }
        if (!response.ok()) {
            throw new IllegalStateException("GCP " + method + " " + path + " returned " + response.status());
        }
    }

    String base() {
        return this.base;
    }

    private GcpResponse exchange(String method, String path, String body, String contentType) {
        URI uri = URI.create(this.base + path);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(this.timeout);
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        }
        else {
            request.method(method, HttpRequest.BodyPublishers.ofString(body)).header("Content-Type", contentType);
        }
        authorize(request, uri, path);
        try {
            HttpResponse<String> response = this.http.send(request.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new GcpResponse(response.statusCode(), response.body());
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("GCP call to " + path + " was interrupted", ex);
        }
        catch (HttpTimeoutException ex) {
            throw new TimedOut("GCP call to " + path + " timed out", ex);
        }
        catch (IOException ex) {
            throw new IllegalStateException("GCP call to " + path + " failed", ex);
        }
    }

    private void authorize(HttpRequest.Builder request, URI uri, String path) {
        if (this.credentials == null) {
            return;
        }
        Map<String, List<String>> headers;
        try {
            headers = this.credentials.getRequestMetadata(uri);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Google credentials could not authorize the call to " + path, ex);
        }
        headers.forEach((name, values) -> values.forEach(value -> request.header(name, value)));
    }

    /** One answer: its status and its body, empty when there is none. */
    public record GcpResponse(int status, String body) {

        public GcpResponse {
            Objects.requireNonNull(body, "body");
        }

        /** Whether the call succeeded, with a 2xx status. */
        public boolean ok() {
            return this.status >= 200 && this.status < 300;
        }
    }

    /** No answer within the request timeout. */
    static final class TimedOut extends IllegalStateException {

        TimedOut(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
