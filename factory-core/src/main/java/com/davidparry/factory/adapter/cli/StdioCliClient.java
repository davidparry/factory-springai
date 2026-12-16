package com.davidparry.factory.adapter.cli;

import java.nio.file.Path;
import java.time.Duration;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts one command server for one session directory. {@code CLI_MCP_ROOT} is that directory.
 * The process is not shared with another session.
 */
public final class StdioCliClient {

    private final String command;

    private final String jar;

    private final Duration timeout;

    private final Transports transports;

    public StdioCliClient(String command, String jar) {
        this(command, jar, Duration.ofSeconds(120), StdioCliClient::connect);
    }

    StdioCliClient(String command, String jar, Duration timeout, Transports transports) {
        this.command = command;
        this.jar = jar;
        this.timeout = timeout;
        this.transports = transports;
    }

    /** Starts the server rooted at {@code directory} and returns the command that talks to it. */
    public SessionCommand open(Path directory) {
        return bind(ready(transport(parameters(directory))));
    }

    ServerParameters parameters(Path directory) {
        return ServerParameters.builder(this.command).args("-jar", this.jar)
                .addEnvVar("CLI_MCP_ROOT", directory.toAbsolutePath().normalize().toString()).build();
    }

    McpSyncClient transport(ServerParameters parameters) {
        return this.transports.open(parameters, this.timeout);
    }

    public static McpSyncClient ready(McpSyncClient client) {
        try {
            client.initialize();
            return client;
        }
        catch (RuntimeException ex) {
            close(client);
            throw new IllegalArgumentException("The session command server did not start.");
        }
    }

    static void close(McpSyncClient client) {
        try {
            client.close();
        }
        catch (RuntimeException ignored) {
            // The process is already gone. The start failure is the one the caller sees.
        }
    }

    static SessionCommand bind(McpSyncClient client) {
        return (command, arguments) -> CliCalls.run(client, command, arguments);
    }

    public static McpSyncClient connect(ServerParameters parameters, Duration timeout) {
        StdioClientTransport transport = new StdioClientTransport(parameters,
                new JacksonMcpJsonMapper(JsonMapper.builder().build()));
        return McpClient.sync(transport).requestTimeout(timeout).initializationTimeout(timeout).build();
    }

    /** Opens the stdio client. A test supplies one that does not start a process. */
    @FunctionalInterface
    interface Transports {

        McpSyncClient open(ServerParameters parameters, Duration timeout);
    }
}
