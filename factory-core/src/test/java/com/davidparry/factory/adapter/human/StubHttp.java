package com.davidparry.factory.adapter.human;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpServer;

/** A loopback HTTP server that records each request and answers from a script, 200 when it runs out. */
final class StubHttp implements AutoCloseable {

    private final HttpServer server;

    private final List<Received> received = new ArrayList<>();

    private final Deque<Reply> replies = new ArrayDeque<>();

    StubHttp() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Reply reply;
            synchronized (this) {
                this.received.add(new Received(exchange.getRequestMethod(), exchange.getRequestURI().toString(),
                        exchange.getRequestHeaders().entrySet().stream().collect(java.util.stream.Collectors.toMap(
                                entry -> entry.getKey().toLowerCase(java.util.Locale.ROOT),
                                entry -> entry.getValue().getFirst())), body));
                reply = this.replies.isEmpty() ? new Reply(200, "", Map.of()) : this.replies.poll();
            }
            reply.headers().forEach((name, value) -> exchange.getResponseHeaders().add(name, value));
            byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(reply.status(), bytes.length == 0 ? -1 : bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        this.server.start();
    }

    URI uri(String path) {
        return URI.create("http://127.0.0.1:" + this.server.getAddress().getPort() + path);
    }

    synchronized StubHttp reply(int status, String body, Map<String, String> headers) {
        this.replies.add(new Reply(status, body, headers));
        return this;
    }

    StubHttp reply(int status) {
        return reply(status, "", Map.of());
    }

    synchronized List<Received> received() {
        return List.copyOf(this.received);
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

    record Received(String method, String path, Map<String, String> headers, String body) {
    }

    private record Reply(int status, String body, Map<String, String> headers) {
    }
}
