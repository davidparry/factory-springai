package com.davidparry.factory.adapter.gcp;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * A local HTTP server that answers each method and path from a script and records what it was
 * sent, so GCP calls can be checked without Google or an emulator.
 */
final class StubGcp implements AutoCloseable {

    record Answer(int status, String body, Duration delay) {
    }

    record Request(String method, String path, Map<String, List<String>> headers, String body) {

        String header(String name) {
            return this.headers.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                    .map(entry -> entry.getValue().getFirst())
                    .findFirst()
                    .orElse(null);
        }
    }

    private final HttpServer server;

    private final Map<String, Queue<Answer>> script = new ConcurrentHashMap<>();

    private final List<Request> requests = new CopyOnWriteArrayList<>();

    StubGcp() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        this.server.createContext("/", this::answer);
        this.server.start();
    }

    String endpoint() {
        return "http://127.0.0.1:" + this.server.getAddress().getPort();
    }

    /** Answers the next call of this method and path, path and query as sent; unscripted calls get 200 and {}. */
    StubGcp on(String method, String path, int status, String body) {
        return on(method, path, new Answer(status, body, Duration.ZERO));
    }

    StubGcp on(String method, String path, Answer answer) {
        this.script.computeIfAbsent(method + " " + path, key -> new ArrayDeque<>()).add(answer);
        return this;
    }

    List<Request> requests() {
        return List.copyOf(this.requests);
    }

    Request last() {
        return this.requests.getLast();
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getRawPath()
                + (exchange.getRequestURI().getRawQuery() == null ? "" : "?" + exchange.getRequestURI().getRawQuery());
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        this.requests.add(new Request(exchange.getRequestMethod(), path, Map.copyOf(exchange.getRequestHeaders()), body));
        Queue<Answer> answers = this.script.get(exchange.getRequestMethod() + " " + path);
        Answer answer = answers == null || answers.isEmpty() ? new Answer(200, "{}", Duration.ZERO) : answers.poll();
        try {
            Thread.sleep(answer.delay());
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        byte[] bytes = answer.body().getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(answer.status(), bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
