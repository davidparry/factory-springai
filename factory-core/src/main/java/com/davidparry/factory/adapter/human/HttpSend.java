package com.davidparry.factory.adapter.human;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Posts a notice over HTTP and says what the reply means for another attempt: a 2xx was sent; a
 * 429 is retried after its {@code Retry-After}; 408 and 5xx and a lost connection are retried; 400,
 * 401, 403, 404 and any other 4xx are not, because the payload, credential or address is wrong.
 */
final class HttpSend {

    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    private static final Set<Integer> RETRIED = Set.of(408, 425, 429);

    private final HttpClient http;

    private final Clock clock;

    HttpSend(HttpClient http, Clock clock) {
        this.http = Objects.requireNonNull(http, "http");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    static HttpClient client() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    Inbox.Attempt post(URI uri, String contentType, String body, Map<String, String> headers) {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(TIMEOUT)
                .header("Content-Type", contentType)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(request::header);
        try {
            HttpResponse<String> response = this.http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            return attempt(response.statusCode(), response.headers().firstValue("Retry-After"));
        }
        catch (HttpTimeoutException ex) {
            return new Inbox.Attempt.Retry("timeout", null);
        }
        catch (IOException ex) {
            return new Inbox.Attempt.Retry("io", null);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return new Inbox.Attempt.Permanent("interrupted");
        }
    }

    /** The body of a 2xx reply, for the token endpoint; empty for any other reply. */
    Optional<String> postForm(URI uri, String form) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        HttpResponse<String> response = this.http.send(request, HttpResponse.BodyHandlers.ofString());
        return response.statusCode() / 100 == 2 ? Optional.of(response.body()) : Optional.empty();
    }

    Inbox.Attempt attempt(int status, Optional<String> retryAfter) {
        if (status / 100 == 2) {
            return new Inbox.Attempt.Sent();
        }
        String error = "http-" + status;
        if (RETRIED.contains(status) || status / 100 == 5) {
            return new Inbox.Attempt.Retry(error, retryAfter.flatMap(this::wait).orElse(null));
        }
        return new Inbox.Attempt.Permanent(error);
    }

    /** {@code Retry-After} as seconds or as an HTTP date. */
    private Optional<Duration> wait(String header) {
        String value = header.strip();
        try {
            return Optional.of(Duration.ofSeconds(Math.max(0, Long.parseLong(value))));
        }
        catch (NumberFormatException notSeconds) {
            try {
                ZonedDateTime at = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME);
                Duration wait = Duration.between(this.clock.instant(), at.toInstant());
                return Optional.of(wait.isNegative() ? Duration.ZERO : wait);
            }
            catch (DateTimeParseException notDate) {
                return Optional.empty();
            }
        }
    }
}
