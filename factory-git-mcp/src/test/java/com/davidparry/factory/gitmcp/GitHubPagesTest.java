package com.davidparry.factory.gitmcp;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GitHubPagesTest {

    @Test
    void aPrivatePayloadIsNotPublicAndAPublicOneIs() {
        assertThat(GitHubPages.isPublic("{\"private\": true}")).isFalse();
        assertThat(GitHubPages.isPublic("{\"private\":false, \"name\":\"petstore-factory\"}")).isTrue();
        assertThat(GitHubPages.isPublic("{\"name\":\"missing\"}")).isFalse();
        assertThat(GitHubPages.isPublic(null)).isFalse();
    }

    @Test
    void theNetworkReaderKeepsAPublicBodyAndRefusesAnythingElse() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/repos/davidparry/petstore-factory", exchange -> respond(exchange, 200, "{\"private\": false}"));
        server.createContext("/repos/davidparry/secret", exchange -> respond(exchange, 404, "{\"message\":\"Not Found\"}"));
        server.start();
        try {
            GitWorkspace.Pages pages = GitHubPages.network();
            URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());

            assertThat(pages.body(base.resolve("/repos/davidparry/petstore-factory"))).contains("\"private\": false");
            assertThatThrownBy(() -> pages.body(base.resolve("/repos/davidparry/secret")))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository is not public.");
        }
        finally {
            server.stop(0);
        }
    }

    @Test
    void anInterruptedReadRefusesTheRepository() {
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> GitHubPages.fetch(HttpClient.newHttpClient(), URI.create("http://127.0.0.1:1/")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("The repository's visibility could not be read.");
        }
        finally {
            Thread.interrupted();
        }
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
