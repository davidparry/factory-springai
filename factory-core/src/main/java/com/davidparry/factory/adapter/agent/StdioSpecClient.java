package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;

import com.davidparry.factory.adapter.cli.StdioCliClient;

/**
 * Starts one spec server for one checkout: the factory-spec-mcp jar, on the java of the JVM the factory
 * runs on, with {@code SPEC_MCP_ROOT} at that checkout, so the server reads and writes the requirements
 * of that project, in every requirements file it holds and the files they include. Its JVM gets a small
 * heap and a quick compiler, which a catalog needs and which leave the factory's own memory alone. The
 * process is not shared with another checkout, the way the session command server is not shared with
 * another session.
 */
public final class StdioSpecClient {

    /** The server JVM's options. */
    static final List<String> OPTIONS = List.of("-Xmx64m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1");

    private final String java;

    private final Supplier<String> jar;

    private final Duration timeout;

    private final Transports transports;

    public StdioSpecClient(Supplier<String> jar) {
        this(java(), jar, Duration.ofSeconds(120), StdioCliClient::connect);
    }

    StdioSpecClient(String java, Supplier<String> jar, Duration timeout, Transports transports) {
        this.java = java;
        this.jar = jar;
        this.timeout = timeout;
        this.transports = transports;
    }

    /** The java launcher of the running JVM. */
    static String java() {
        return Path.of(System.getProperty("java.home"), "bin", "java").toString();
    }

    /** The client of the server rooted at the checkout at {@code directory}, once it has started. */
    public McpSyncClient open(Path directory) {
        ServerParameters parameters = parameters(directory);
        try {
            return StdioCliClient.ready(this.transports.open(parameters, this.timeout));
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("The spec MCP server did not start from " + parameters.getArgs().getLast()
                    + " for " + directory + ".", ex);
        }
    }

    /** Every tool {@code client}'s server offers, as a callback a model can call. */
    static List<ToolCallback> tools(McpSyncClient client) {
        return List.of(SyncMcpToolCallbackProvider.builder().mcpClients(client).build().getToolCallbacks());
    }

    /** The name and version {@code client}'s server gave in its handshake, such as {@code factory-spec-mcp 0.0.26}. */
    static String release(McpSyncClient client) {
        Implementation server = client.getServerInfo();
        return server == null ? "" : (server.name() + " " + server.version()).strip();
    }

    ServerParameters parameters(Path directory) {
        List<String> args = new ArrayList<>(OPTIONS);
        args.add("-jar");
        args.add(this.jar.get());
        return ServerParameters.builder(this.java).args(args)
                .addEnvVar("SPEC_MCP_ROOT", directory.toAbsolutePath().normalize().toString()).build();
    }

    /** Opens the stdio client. A test supplies one that does not start a process. */
    @FunctionalInterface
    interface Transports {

        McpSyncClient open(ServerParameters parameters, Duration timeout);
    }
}
