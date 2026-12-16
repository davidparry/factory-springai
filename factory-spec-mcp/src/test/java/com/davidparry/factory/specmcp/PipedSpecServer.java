package com.davidparry.factory.specmcp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * A {@link SpecServer} on in-process pipes, spoken to as the factory's client speaks to the real one:
 * newline-delimited JSON-RPC, an initialize handshake first, then tool calls.
 */
public final class PipedSpecServer implements AutoCloseable {

    /** One tool call's reply: its text and whether it is a refusal. */
    public record Reply(String text, boolean isError) {
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final PipedOutputStream toServer = new PipedOutputStream();

    private final BufferedReader fromServer;

    private final McpSyncServer server;

    private final Map<String, Object> handshake;

    private int nextId = 1;

    public PipedSpecServer(Path root) throws IOException {
        PipedInputStream serverIn = new PipedInputStream(this.toServer, 1 << 20);
        PipedOutputStream serverOut = new PipedOutputStream();
        this.fromServer = new BufferedReader(
                new InputStreamReader(new PipedInputStream(serverOut, 1 << 20), StandardCharsets.UTF_8));
        this.server = SpecServer.start(root,
                new StdioServerTransportProvider(new JacksonMcpJsonMapper(JSON), serverIn, serverOut));
        this.handshake = request("initialize", Map.of("protocolVersion", "2025-06-18", "capabilities", Map.of(),
                "clientInfo", Map.of("name", "factory-spec-mcp-test", "version", "1")));
        send(Map.of("jsonrpc", "2.0", "method", "notifications/initialized"));
    }

    /** The {@code result} of the initialize handshake. */
    Map<String, Object> handshake() {
        return this.handshake;
    }

    /** The tools the server lists, each as its JSON object. */
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> tools() {
        return (List<Map<String, Object>>) request("tools/list", Map.of()).get("tools");
    }

    /** Call {@code name} with {@code arguments}. */
    @SuppressWarnings("unchecked")
    public Reply call(String name, Map<String, Object> arguments) {
        Map<String, Object> result = request("tools/call", Map.of("name", name, "arguments", arguments));
        List<Map<String, Object>> content = (List<Map<String, Object>>) result.get("content");
        return new Reply((String) content.get(0).get("text"), Boolean.TRUE.equals(result.get("isError")));
    }

    /** The JSON-RPC response to {@code method}, its {@code result} or, for a protocol error, its {@code error}. */
    @SuppressWarnings("unchecked")
    Map<String, Object> request(String method, Map<String, Object> params) {
        int id = this.nextId++;
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("jsonrpc", "2.0");
        message.put("id", id);
        message.put("method", method);
        message.put("params", params);
        send(message);
        try {
            for (String line = this.fromServer.readLine(); line != null; line = this.fromServer.readLine()) {
                Map<String, Object> response = JSON.readValue(line, new TypeReference<Map<String, Object>>() {
                });
                if (Integer.valueOf(id).equals(response.get("id"))) {
                    return (Map<String, Object>) response.getOrDefault("result", response.get("error"));
                }
            }
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        throw new IllegalStateException("The server closed its output before answering " + method);
    }

    private void send(Map<String, Object> message) {
        try {
            this.toServer.write((JSON.writeValueAsString(message) + "\n").getBytes(StandardCharsets.UTF_8));
            this.toServer.flush();
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Override
    public void close() throws IOException {
        this.server.closeGracefully();
        this.toServer.close();
    }
}
