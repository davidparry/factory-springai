package com.davidparry.factory.adapter.improvement;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import static org.assertj.core.api.Assertions.assertThat;

/** A GitHub call carries the token and the API version, and a failed call reads as an empty body. */
class HttpGitHubClientTest {

    @Test
    void theDefaultClientTalksToGitHub() {
        assertThat(new HttpGitHubClient()).isNotNull();
    }

    private final List<String> requests = new CopyOnWriteArrayList<>();

    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            this.requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath() + " | "
                    + exchange.getRequestHeaders().getFirst("Authorization") + " | "
                    + exchange.getRequestHeaders().getFirst("X-GitHub-Api-Version") + " | "
                    + exchange.getRequestHeaders().getFirst("Content-Type") + " | " + body);
            boolean missing = exchange.getRequestURI().getPath().endsWith("/missing.md");
            byte[] reply = (missing ? "{\"message\":\"Not Found\"}" : "{\"sha\":\"abc\"}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(missing ? 404 : 200, reply.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(reply);
            }
        });
        this.server.start();
    }

    @AfterEach
    void stop() {
        this.server.stop(0);
    }

    @Test
    void aReadCarriesTheTokenAndTheApiVersion() {
        String reply = client().request("GET", "/repos/davidparry/factory-springai/git/ref/heads/trunk", null, "secret");

        assertThat(reply).isEqualTo("{\"sha\":\"abc\"}");
        assertThat(this.requests)
                .containsExactly("GET /repos/davidparry/factory-springai/git/ref/heads/trunk | Bearer secret | 2022-11-28 | null | ");
    }

    @Test
    void aWriteSendsItsBodyAsJson() {
        client().request("PUT", "/repos/davidparry/factory-springai/contents/agents/readiness/system.md",
                "{\"content\":\"bmFycm93ZXI=\"}", "secret");
        client().request("POST", "/repos/davidparry/factory-springai/pulls", null, "secret");

        assertThat(this.requests).containsExactly(
                "PUT /repos/davidparry/factory-springai/contents/agents/readiness/system.md | Bearer secret | 2022-11-28"
                        + " | application/json | {\"content\":\"bmFycm93ZXI=\"}",
                "POST /repos/davidparry/factory-springai/pulls | Bearer secret | 2022-11-28 | application/json | ");
    }

    @Test
    void aMissingFileOrAnUnreachableApiReadsAsAnEmptyBody() throws IOException {
        int closed;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            closed = socket.getLocalPort();
        }

        assertThat(client().request("GET", "/repos/davidparry/factory-springai/contents/missing.md", null, "secret"))
                .isEmpty();
        assertThat(new HttpGitHubClient("http://127.0.0.1:" + closed)
                .request("GET", "/repos/davidparry/factory-springai", null, "secret")).isEmpty();
    }

    @Test
    void anInterruptedCallReadsAsAnEmptyBodyAndKeepsTheInterrupt() {
        HttpGitHubClient client = client();
        Thread.currentThread().interrupt();
        try {
            assertThat(client.request("GET", "/repos/davidparry/factory-springai", null, "secret")).isEmpty();
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
        assertThat(this.requests).isEmpty();
    }

    private HttpGitHubClient client() {
        return new HttpGitHubClient("http://127.0.0.1:" + this.server.getAddress().getPort());
    }
}
