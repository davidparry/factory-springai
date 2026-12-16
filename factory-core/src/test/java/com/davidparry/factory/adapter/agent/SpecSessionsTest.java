package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.execution.ToolExecutionException;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ClientCapabilities;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import io.modelcontextprotocol.spec.McpSchema.JsonSchema;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpecSessionsTest {

    private static final Duration IDLE = Duration.ofMinutes(10);

    @TempDir
    private Path checkout;

    private final AtomicLong clock = new AtomicLong();

    @Test
    void onlyTheRequirementAndSpecToolsAreGivenAndEachCallIsAutomatic() {
        McpSyncClient server = server("list_requirements", "requirement_create", "include_add", "requirement_ask",
                "run_tests", "command_run");
        SpecSessions sessions = SpecSessions.opening(root -> server, true);

        assertThat(sessions.tools(this.checkout)).extracting(callback -> callback.getToolDefinition().name())
                .containsExactly("list_requirements", "requirement_create");
        assertThat(sessions.tools(this.checkout)).allSatisfy(callback ->
                assertThat(callback).isInstanceOf(AutomaticToolCallback.class));
        assertThat(sessions.client(this.checkout)).contains(server);
        assertThat(sessions.require(this.checkout)).isEmpty();
    }

    @Test
    void aServerThatDoesNotStartBlocksWithItsReason() {
        SpecSessions sessions = SpecSessions.opening(root -> {
            throw new IllegalStateException("The spec MCP server did not start from server.jar.");
        }, true);

        assertThat(sessions.require(this.checkout)).contains("The spec MCP server did not start from server.jar.");
        assertThat(sessions.tools(this.checkout)).isEmpty();
        assertThat(sessions.client(this.checkout)).isEmpty();
    }

    @Test
    void aServerThatFailsWithoutAReasonIsNamedByItsCheckout() {
        for (String reason : new String[] { null, " " }) {
            SpecSessions sessions = SpecSessions.opening(root -> {
                throw new IllegalStateException(reason);
            }, true);

            assertThat(sessions.require(this.checkout))
                    .contains("The spec MCP server did not start for " + this.checkout + ".");
        }
    }

    @Test
    void aServerWhoseToolsCannotBeListedIsClosedAndBlocks() {
        McpSyncClient server = mock(McpSyncClient.class);
        when(server.listTools()).thenThrow(new IllegalStateException("the server went away"));
        when(server.closeGracefully()).thenThrow(new IllegalStateException("already gone"));
        SpecSessions sessions = SpecSessions.opening(root -> server, true);

        assertThat(sessions.require(this.checkout)).contains("the server went away");
        verify(server).closeGracefully();
        assertThat(sessions.client(this.checkout)).isEmpty();
    }

    @Test
    void noServerStartsNothingAndBlocksNothing() {
        SpecSessions sessions = SpecSessions.none();

        assertThat(sessions.tools(this.checkout)).isEmpty();
        assertThat(sessions.client(this.checkout)).isEmpty();
        assertThat(sessions.require(this.checkout)).isEmpty();
        assertThat(sessions.release()).isEmpty();
        sessions.close();
    }

    @Test
    void aServerIsStartedOncePerCheckout() {
        List<Path> started = new ArrayList<>();
        McpSyncClient server = server("list_requirements");
        SpecSessions sessions = SpecSessions.opening(root -> {
            started.add(root);
            return server;
        }, true);

        sessions.tools(this.checkout);
        sessions.client(this.checkout);
        sessions.require(this.checkout);

        assertThat(started).containsExactly(this.checkout);
    }

    @Test
    void theReleaseIsTheNameAndVersionTheServerGaveOnceOneStarted() {
        McpSyncClient server = server("list_requirements");
        when(server.getServerInfo()).thenReturn(new Implementation("factory-spec-mcp", "0.0.26"));
        SpecSessions sessions = SpecSessions.opening(root -> server, true);

        assertThat(sessions.release()).isEmpty();
        assertThat(sessions.require(this.checkout)).isEmpty();
        assertThat(sessions.release()).isEqualTo("factory-spec-mcp 0.0.26");
    }

    @Test
    void aServerIdleForThePeriodIsClosedAndStartedAgainOnTheNextCall() {
        List<McpSyncClient> started = new ArrayList<>();
        SpecSessions sessions = SpecSessions.idling(root -> {
            McpSyncClient server = server("list_requirements");
            started.add(server);
            return server;
        }, IDLE, this.clock::get);

        sessions.require(this.checkout);
        this.clock.addAndGet(IDLE.minusSeconds(1).toNanos());
        sessions.sweep();
        assertThat(sessions.client(this.checkout)).as("a call within the period keeps the server").containsSame(
                started.getFirst());

        this.clock.addAndGet(IDLE.toNanos());
        sessions.sweep();
        verify(started.getFirst()).closeGracefully();
        assertThat(sessions.client(this.checkout)).containsSame(started.getLast());
        assertThat(started).hasSize(2);
    }

    @Test
    void aToolGivenBeforeItsServerClosedReachesTheServerRunningAtTheCall() {
        List<McpSyncClient> started = new ArrayList<>();
        SpecSessions sessions = SpecSessions.idling(root -> {
            McpSyncClient server = server("list_requirements");
            when(server.callTool(any(CallToolRequest.class))).thenReturn(
                    new CallToolResult(List.of(new TextContent("{\"requirements\":[]}")), false, null, Map.of()));
            started.add(server);
            return server;
        }, IDLE, this.clock::get);
        ToolCallback tool = sessions.tools(this.checkout).getFirst();

        this.clock.addAndGet(IDLE.toNanos());
        sessions.sweep();
        assertThat(tool.call("{}")).contains("requirements");
        assertThat(tool.call("{}", new ToolContext(Map.of()))).contains("requirements");
        assertThat(tool.getToolMetadata()).isNotNull();

        assertThat(started).hasSize(2);
        verify(started.getFirst(), never()).callTool(any(CallToolRequest.class));
    }

    @Test
    void aToolWhoseServerCannotStartAgainTellsTheModelWhy() {
        AtomicLong opened = new AtomicLong();
        SpecSessions sessions = SpecSessions.idling(root -> {
            if (opened.incrementAndGet() > 1) {
                throw new IllegalStateException("The spec MCP server did not start from server.jar.");
            }
            return server("list_requirements");
        }, IDLE, this.clock::get);
        ToolCallback tool = sessions.tools(this.checkout).getFirst();

        this.clock.addAndGet(IDLE.toNanos());
        sessions.sweep();
        assertThatThrownBy(() -> tool.call("{}")).isInstanceOf(ToolExecutionException.class)
                .hasRootCauseMessage("The spec MCP server did not start from server.jar.");
    }

    @Test
    void aToolTheServerNoLongerOffersOnceStartedAgainTellsTheModelSo() {
        List<McpSyncClient> servers = new ArrayList<>(List.of(server("list_requirements"), server("get_requirement")));
        SpecSessions sessions = SpecSessions.idling(root -> servers.removeFirst(), IDLE, this.clock::get);
        ToolCallback tool = sessions.tools(this.checkout).getFirst();

        this.clock.addAndGet(IDLE.toNanos());
        sessions.sweep();
        assertThatThrownBy(() -> tool.call("{}")).isInstanceOf(ToolExecutionException.class)
                .hasRootCauseMessage("The spec MCP server for " + this.checkout + " no longer offers list_requirements.");
    }

    @Test
    void closingTheSessionsClosesEveryServer() {
        McpSyncClient server = server("list_requirements");
        SpecSessions sessions = SpecSessions.opening(root -> server, true);
        sessions.require(this.checkout);
        sessions.require(this.checkout.resolve("other"));

        sessions.close();

        verify(server, times(2)).closeGracefully();
    }

    @Test
    void startedSessionsLookForTheJarOnlyWhenACheckoutAsksAndStopTheirIdleCheckWhenClosed() {
        List<String> asked = new ArrayList<>();
        try (SpecSessions sessions = SpecSessions.start(() -> {
            asked.add("jar");
            throw new IllegalStateException("The spec MCP server jar server.jar is not there.");
        }, IDLE)) {
            assertThat(asked).isEmpty();
            assertThat(sessions.require(this.checkout)).contains("The spec MCP server jar server.jar is not there.");
            assertThat(asked).containsExactly("jar");
        }
    }

    /** A started spec server, as its client knows it after the handshake, that offers {@code names}. */
    static McpSyncClient server(String... names) {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.getClientCapabilities()).thenReturn(ClientCapabilities.builder().build());
        when(client.getClientInfo()).thenReturn(new Implementation("factory", "test"));
        JsonSchema schema = new JsonSchema("object", Map.of(), List.of(), null, null, null);
        when(client.listTools()).thenReturn(new ListToolsResult(Arrays.stream(names)
                .map(name -> Tool.builder().name(name).description(name + ".").inputSchema(schema).build())
                .toList(), null));
        return client;
    }
}
