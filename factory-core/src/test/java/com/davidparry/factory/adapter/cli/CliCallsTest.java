package com.davidparry.factory.adapter.cli;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Content;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CliCallsTest {

    @Test
    void aCommandSendsTheProgramAndReturnsTheServerText() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(any(CallToolRequest.class))).thenAnswer(invocation -> {
            CallToolRequest request = invocation.getArgument(0);
            assertThat(request.name()).isEqualTo("run_command");
            assertThat(request.arguments()).containsEntry("command", "pwd");
            assertThat(request.arguments()).containsEntry("arguments", List.of());
            return result(false, new TextContent("ran"), mock(Content.class), new TextContent("here"));
        });

        assertThat(CliCalls.run(client, "pwd", null)).isEqualTo("ran\nhere");
    }

    @Test
    void anErrorResultReturnsTheRefusalAndABlankErrorSaysTheCommandWasRefused() {
        McpSyncClient client = mock(McpSyncClient.class);
        CallToolResult noContent = mock(CallToolResult.class);
        when(noContent.isError()).thenReturn(true);
        when(noContent.content()).thenReturn(null);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(result(true, new TextContent("outside")))
                .thenReturn(noContent).thenReturn(result(true)).thenReturn(result(false, mock(Content.class)));

        assertThat(CliCalls.run(client, "ls", List.of("/tmp"))).isEqualTo("outside");
        assertThat(CliCalls.run(client, "ls", List.of())).isEqualTo("The command was refused.");
        assertThat(CliCalls.run(client, "ls", List.of())).isEqualTo("The command was refused.");
        assertThat(CliCalls.run(client, "ls", List.of())).isEmpty();
    }

    private static CallToolResult result(boolean error, Content... content) {
        return new CallToolResult(List.of(content), error, null, Map.of());
    }
}
