package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads whether a GitHub repository is public. The body is the JSON GitHub returns for that
 * repository. A missing {@code private} field, or {@code private: true}, is not public.
 */
public final class GitHubPages {

    private static final Pattern PRIVATE = Pattern.compile("\"private\"\\s*:\\s*(true|false)");

    private GitHubPages() {
    }

    /** Whether {@code body} is a public repository's JSON. */
    public static boolean isPublic(String body) {
        Matcher matcher = PRIVATE.matcher(body == null ? "" : body);
        return matcher.find() && "false".equals(matcher.group(1));
    }

    /** A page reader that calls GitHub's public API. A status other than 200 is not a public repository. */
    public static GitWorkspace.Pages network() {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        return uri -> fetch(client, uri);
    }

    static String fetch(HttpClient client, URI uri) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(20))
                .header("Accept", "application/vnd.github+json").header("User-Agent", "factory-git-mcp").GET()
                .build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalArgumentException("The repository is not public.");
            }
            return response.body();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException("The repository's visibility could not be read.");
        }
    }
}
