package com.davidparry.factory.adapter.improvement;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * The GitHub REST API over {@link HttpClient}. A non-2xx response comes back as an empty body so a
 * missing file can be created, and a failure to open the pull request is reported by an empty URL.
 */
public final class HttpGitHubClient implements GitHubChangePublisher.GitHubClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private final String api;

    public HttpGitHubClient() {
        this("https://api.github.com");
    }

    /** A client whose calls go to {@code api} instead of GitHub, for tests. */
    HttpGitHubClient(String api) {
        this.api = api;
    }

    @Override
    public String request(String method, String path, String body, String token) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(this.api + path))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28");
        if ("GET".equals(method)) {
            request.GET();
        }
        else {
            request.method(method, HttpRequest.BodyPublishers.ofString(body == null ? "" : body))
                    .header("Content-Type", "application/json");
        }
        try {
            HttpResponse<String> response = this.http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                return "";
            }
            return response.body();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "";
        }
        catch (java.io.IOException ex) {
            return "";
        }
    }
}
