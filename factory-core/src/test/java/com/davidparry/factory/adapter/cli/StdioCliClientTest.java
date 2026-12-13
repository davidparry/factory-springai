package com.davidparry.factory.adapter.cli;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StdioCliClientTest {

    @TempDir
    private Path sandbox;

    @Test
    void theServerIsRootedAtTheSessionDirectory() {
        Path session = this.sandbox.resolve("session-a");
        StdioCliClient client = new StdioCliClient("java", "cli.jar");
        ServerParameters parameters = client.parameters(session);

        assertThat(parameters.getCommand()).isEqualTo("java");
        assertThat(parameters.getArgs()).containsExactly("-jar", "cli.jar");
        assertThat(parameters.getEnv()).containsEntry("CLI_MCP_ROOT", session.toAbsolutePath().normalize().toString());
        assertThat(parameters.getEnv().get("CLI_MCP_ROOT")).doesNotEndWith("session-b");
    }

    @Test
    void openingBindsAServerThatStarted() {
        Path session = this.sandbox.resolve("session-a");
        McpSyncClient started = mock(McpSyncClient.class);
        when(started.callTool(any())).thenReturn(new CallToolResult(List.of(new TextContent("ok")), false, null,
                java.util.Map.of()));
        StdioCliClient client = new StdioCliClient("java", "cli.jar", Duration.ofSeconds(2), (parameters, timeout) -> {
            assertThat(timeout).isEqualTo(Duration.ofSeconds(2));
            return started;
        });

        assertThat(client.open(session).run("pwd", List.of())).isEqualTo("ok");
        verify(started).initialize();
    }

    @Test
    void openingUsesTheTransportAndAFailedHandshakeIsReported() {
        Path session = this.sandbox.resolve("session-a");
        StdioCliClient client = new StdioCliClient("java", "cli.jar", Duration.ofMillis(200), (parameters, timeout) -> {
            assertThat(parameters.getEnv()).containsEntry("CLI_MCP_ROOT", session.toAbsolutePath().normalize()
                    .toString());
            assertThat(timeout).isEqualTo(Duration.ofMillis(200));
            throw new IllegalStateException("down");
        });

        assertThatThrownBy(() -> client.open(session)).isInstanceOf(IllegalStateException.class).hasMessage("down");
    }

    @Test
    void aClientThatStartsIsBoundAndAClientThatDoesNotStartIsClosed() {
        McpSyncClient started = mock(McpSyncClient.class);
        when(started.callTool(any())).thenReturn(new CallToolResult(List.of(new TextContent("ok")), false, null,
                java.util.Map.of()));
        assertThat(StdioCliClient.ready(started)).isSameAs(started);
        assertThat(StdioCliClient.bind(started).run("pwd", List.of())).isEqualTo("ok");

        McpSyncClient failed = mock(McpSyncClient.class);
        when(failed.initialize()).thenThrow(new IllegalStateException("down"));
        doThrow(new IllegalStateException("closed")).when(failed).close();
        assertThatThrownBy(() -> StdioCliClient.ready(failed)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The session command server did not start.");

        McpSyncClient quiet = mock(McpSyncClient.class);
        StdioCliClient.close(quiet);
        verify(quiet).close();
    }

    @Test
    void buildingTheTransportDoesNotRequireARunningServer() {
        ServerParameters parameters = ServerParameters.builder("/usr/bin/true").build();
        McpSyncClient client = StdioCliClient.connect(parameters, Duration.ofMillis(500));

        assertThat(client).isNotNull();
        client.close();
    }
}
