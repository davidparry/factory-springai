package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import tools.jackson.databind.json.JsonMapper;

/**
 * Starts one spec server for one checkout: the factory-spec-mcp jar, on the java of the JVM the factory
 * runs on, with {@code SPEC_MCP_ROOT} at that checkout, so the server reads and writes the requirements
 * of that project, in every requirements file it holds and the files they include. Its JVM gets a small
 * heap and a quick compiler, which a catalog needs and which leave the factory's own memory alone. The
 * process is not shared with another checkout.
 *
 * <p>{@code SPEC_MCP_RUN_ENABLED}, {@code SPEC_MCP_RUN_TIMEOUT} and {@code SPEC_MCP_RUN_SANDBOX} tell
 * the server whether it may run the checkout's tests, for how long, and whether in a container or on
 * this host, as {@link Runs} says. The server starts a build with the command its build definition
 * gives, and only the variables a build tool needs to find itself, a JDK and their caches, such as
 * {@code PATH}, {@code HOME}, {@code JAVA_HOME} and the Maven and Gradle homes, so none of the
 * factory's secrets reaches a build the client's repository controls. A call on the server may take
 * two minutes, or as long as a run and half a minute more when runs are on.
 */
public final class StdioSpecClient {

    /** The server JVM's options. */
    static final List<String> OPTIONS = List.of("-Xmx64m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1");

    /** How long a call on the server may take when it runs no test. */
    static final Duration CALL = Duration.ofSeconds(120);

    /** How much longer than a test run a call on the server may take, for the reports and the reply. */
    static final Duration MARGIN = Duration.ofSeconds(30);

    private final String java;

    private final Supplier<String> jar;

    private final Duration timeout;

    private final Runs runs;

    private final Transports transports;

    public StdioSpecClient(Supplier<String> jar, Runs runs) {
        this(java(), jar, runs.call(), runs, StdioSpecClient::connect);
    }

    StdioSpecClient(String java, Supplier<String> jar, Duration timeout, Runs runs, Transports transports) {
        this.java = java;
        this.jar = jar;
        this.timeout = timeout;
        this.runs = runs;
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
            return ready(this.transports.open(parameters, this.timeout));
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
                .addEnvVar("SPEC_MCP_ROOT", directory.toAbsolutePath().normalize().toString())
                .addEnvVar("SPEC_MCP_RUN_ENABLED", String.valueOf(this.runs.enabled()))
                .addEnvVar("SPEC_MCP_RUN_TIMEOUT", String.valueOf(this.runs.timeout().toSeconds()))
                .addEnvVar("SPEC_MCP_RUN_SANDBOX", this.runs.sandbox())
                .build();
    }

    static McpSyncClient ready(McpSyncClient client) {
        try {
            client.initialize();
            return client;
        }
        catch (RuntimeException ex) {
            close(client);
            throw new IllegalArgumentException("The spec MCP server did not start.");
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

    static McpSyncClient connect(ServerParameters parameters, Duration timeout) {
        StdioClientTransport transport = new StdioClientTransport(parameters,
                new JacksonMcpJsonMapper(JsonMapper.builder().build()));
        return McpClient.sync(transport).requestTimeout(timeout).initializationTimeout(timeout).build();
    }

    /**
     * Whether a spec server may run its checkout's tests, how long one run may take before it is
     * stopped with every process it started: four minutes unless {@code timeout} names a positive
     * duration, and whether the build runs in a container ({@code docker}, the default) or on this
     * host ({@code host}).
     */
    public record Runs(boolean enabled, Duration timeout, String sandbox) {

        static final Duration TIMEOUT = Duration.ofMinutes(4);

        static final String DOCKER = "docker";

        static final String HOST = "host";

        /** No test runs. */
        public static final Runs OFF = new Runs(false, TIMEOUT);

        public Runs {
            timeout = timeout == null || !timeout.isPositive() ? TIMEOUT : timeout;
            sandbox = HOST.equals(sandbox) ? HOST : DOCKER;
        }

        /** Container execution, the default. */
        public Runs(boolean enabled, Duration timeout) {
            this(enabled, timeout, DOCKER);
        }

        /** How long a call on the server may take: {@link #CALL}, or a run and {@link #MARGIN} when that is longer. */
        Duration call() {
            Duration run = this.timeout.plus(MARGIN);
            return this.enabled && run.compareTo(CALL) > 0 ? run : CALL;
        }
    }

    /** Opens the stdio client. A test supplies one that does not start a process. */
    @FunctionalInterface
    interface Transports {

        McpSyncClient open(ServerParameters parameters, Duration timeout);
    }
}
