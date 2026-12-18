package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import io.modelcontextprotocol.client.McpSyncClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.ai.tool.metadata.ToolMetadata;

/**
 * The spec server of each checkout a session opens: one factory-spec-mcp process per checkout, rooted
 * at it. An agent is given only the server's requirement and spec tools in {@link SpecMcpTools#SPEC}
 * and its project reads in {@link SpecMcpTools#PROJECT_READS}, as {@link SpecMcpTools} picks them per
 * agent, each one made with {@code by: automatic} by {@link AutomaticToolCallback}, so no agent can
 * relay a person's approval. The factory keeps the server's client for its own calls, which write a
 * project's tests and run them.
 *
 * <p>A server starts when a step first asks for its checkout, and is closed once it has gone the idle
 * period without a call, which is checked once every idle period. The next call starts it again: a
 * tool an agent was given reaches whichever server runs for its checkout at the time, and a caller
 * asks for the client again rather than keep one across a step. Closing the sessions closes every
 * server.
 *
 * <p>Built by {@link #start}, the sessions are required: a checkout whose server does not start blocks
 * the catalog step, which is the step that first writes requirements. Built by {@link #none()}, as a
 * caller without a catalog does, no server is started, nothing is blocked, and nothing is written.
 */
public final class SpecSessions implements AutoCloseable {

    private final Opener opener;

    private final long idle;

    private final LongSupplier clock;

    private final boolean required;

    private final ConcurrentHashMap<Path, Server> opened = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<Path, String> refused = new ConcurrentHashMap<>();

    private volatile String release = "";

    private volatile ScheduledExecutorService sweeper;

    private SpecSessions(Opener opener, Duration idle, LongSupplier clock, boolean required) {
        this.opener = Objects.requireNonNull(opener, "opener");
        this.idle = idle.toNanos();
        this.clock = Objects.requireNonNull(clock, "clock");
        this.required = required;
    }

    /** No spec server: no tools, no writes, and no step is blocked for want of one. */
    public static SpecSessions none() {
        return new SpecSessions(checkout -> null, Duration.ZERO, System::nanoTime, false);
    }

    /**
     * One server per checkout, started from the factory-spec-mcp jar {@code jar} names, and closed after
     * {@code idle} without a call. No server runs a test.
     */
    public static SpecSessions start(Supplier<String> jar, Duration idle) {
        return start(jar, idle, StdioSpecClient.Runs.OFF);
    }

    /** The same, with each server running its checkout's tests as {@code runs} says. */
    public static SpecSessions start(Supplier<String> jar, Duration idle, StdioSpecClient.Runs runs) {
        SpecSessions sessions = new SpecSessions(new StdioSpecClient(jar, runs)::open, idle, System::nanoTime, true);
        sessions.sweeper = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().name("spec-sessions-idle").daemon().factory());
        sessions.sweeper.scheduleWithFixedDelay(sessions::sweep, idle.toNanos(), idle.toNanos(), TimeUnit.NANOSECONDS);
        return sessions;
    }

    /** Sessions whose servers {@code opener} starts, for a test that starts no process. */
    static SpecSessions opening(Opener opener, boolean required) {
        return new SpecSessions(opener, Duration.ofHours(1), System::nanoTime, required);
    }

    /** Sessions whose servers {@code opener} starts and that {@code clock} says how long each has been idle. */
    static SpecSessions idling(Opener opener, Duration idle, LongSupplier clock) {
        return new SpecSessions(opener, idle, clock, true);
    }

    /**
     * Why the catalog must not write in {@code checkout}, or empty when its spec server is up.
     * A caller that requires no server is never blocked.
     */
    public Optional<String> require(Path checkout) {
        if (!this.required) {
            return Optional.empty();
        }
        server(checkout);
        return Optional.ofNullable(this.refused.get(checkout));
    }

    /** The spec tools an agent is given on {@code checkout}'s server, started the first time it is asked for. */
    public List<ToolCallback> tools(Path checkout) {
        return server(checkout).tools().values().stream()
                .map(listed -> (ToolCallback) new AutomaticToolCallback(new CompactToolCallback(new Running(checkout,
                        listed))))
                .toList();
    }

    /** The factory's own client on {@code checkout}'s server; empty when there is none or it did not start. */
    public Optional<McpSyncClient> client(Path checkout) {
        return Optional.ofNullable(server(checkout).client());
    }

    /**
     * The name and version the spec server gave in its handshake, such as {@code factory-spec-mcp 0.0.26},
     * once one started; blank before.
     */
    public String release() {
        return this.release;
    }

    /** Closes every server that has gone the idle period without a call; the next call starts it again. */
    void sweep() {
        long now = this.clock.getAsLong();
        for (Path checkout : this.opened.keySet()) {
            this.opened.computeIfPresent(checkout, (root, server) -> {
                if (now - server.used < this.idle) {
                    return server;
                }
                server.close();
                return null;
            });
        }
    }

    /** Stops the idle check and closes every server. */
    @Override
    public void close() {
        if (this.sweeper != null) {
            this.sweeper.shutdownNow();
        }
        for (Path checkout : this.opened.keySet()) {
            this.opened.computeIfPresent(checkout, (root, server) -> {
                server.close();
                return null;
            });
        }
    }

    private Server server(Path checkout) {
        return this.opened.compute(checkout, (root, running) -> {
            Server server = running != null ? running : open(root);
            server.used = this.clock.getAsLong();
            return server;
        });
    }

    private Server open(Path root) {
        this.refused.remove(root);
        McpSyncClient client = null;
        try {
            client = this.opener.open(root);
            if (client == null) {
                return new Server(null, Map.of());
            }
            Map<String, ToolCallback> tools = new LinkedHashMap<>();
            for (ToolCallback callback : StdioSpecClient.tools(client)) {
                if (SpecMcpTools.spec(callback.getToolDefinition().name())) {
                    tools.put(callback.getToolDefinition().name(), callback);
                }
            }
            String named = StdioSpecClient.release(client);
            if (!named.isEmpty()) {
                this.release = named;
            }
            return new Server(client, tools);
        }
        catch (RuntimeException ex) {
            stop(client);
            this.refused.put(root, ex.getMessage() == null || ex.getMessage().isBlank()
                    ? "The spec MCP server did not start for " + root + "." : ex.getMessage());
            return new Server(null, Map.of());
        }
    }

    private static void stop(McpSyncClient client) {
        if (client == null) {
            return;
        }
        try {
            client.closeGracefully();
        }
        catch (RuntimeException ex) {
            // The process is gone already, which is what closing it was for.
        }
    }

    /** A started server: the factory's client, the tools an agent is given by name, and when it was last called. */
    private static final class Server {

        private final McpSyncClient client;

        private final Map<String, ToolCallback> tools;

        private volatile long used;

        private Server(McpSyncClient client, Map<String, ToolCallback> tools) {
            this.client = client;
            this.tools = tools;
        }

        McpSyncClient client() {
            return this.client;
        }

        Map<String, ToolCallback> tools() {
            return this.tools;
        }

        void close() {
            stop(this.client);
        }
    }

    /**
     * One spec tool of a checkout, as it was listed, called on the server that runs for the checkout at
     * the time of the call, which may have started again since the tool was given.
     */
    private final class Running implements ToolCallback {

        private final Path checkout;

        private final ToolCallback listed;

        private Running(Path checkout, ToolCallback listed) {
            this.checkout = checkout;
            this.listed = listed;
        }

        @Override
        public ToolDefinition getToolDefinition() {
            return this.listed.getToolDefinition();
        }

        @Override
        public ToolMetadata getToolMetadata() {
            return this.listed.getToolMetadata();
        }

        @Override
        public String call(String toolInput) {
            return running().call(toolInput);
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            return running().call(toolInput, toolContext);
        }

        private ToolCallback running() {
            ToolCallback callback = server(this.checkout).tools().get(getToolDefinition().name());
            if (callback == null) {
                throw new ToolExecutionException(getToolDefinition(), new IllegalStateException(
                        SpecSessions.this.refused.getOrDefault(this.checkout, "The spec MCP server for "
                                + this.checkout + " no longer offers " + getToolDefinition().name() + ".")));
            }
            return callback;
        }
    }

    /** Starts the spec server rooted at one checkout; {@code null} when there is none to start. */
    @FunctionalInterface
    public interface Opener {

        McpSyncClient open(Path checkout);
    }
}
