package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** MCP discovery asks a server that fails to list its tools once more before skipping it. */
class McpServersTest {

    @Test
    void aServerThatFailsOnceIsFoundOnTheRetry() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenThrow(new IllegalStateException("down")).thenReturn(tools("clone_repository"));

        assertThat(McpServers.find(List.of(client), "clone_repository")).isSameAs(client);
        verify(client, times(2)).listTools();
    }

    @Test
    void aServerThatKeepsFailingIsSkipped() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenThrow(new IllegalStateException("down"));

        assertThat(McpServers.find(List.of(client), "clone_repository")).isNull();
        verify(client, times(2)).listTools();
    }

    @Test
    void aServerThatDoesNotListTheToolIsSkipped() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenReturn(tools("lookup"));

        assertThat(McpServers.find(List.of(client), "clone_repository")).isNull();
    }

    private static ListToolsResult tools(String name) {
        return new ListToolsResult(List.of(Tool.builder(name).description(name).inputSchema(Map.of("type", "object"))
                .build()), null);
    }
}
