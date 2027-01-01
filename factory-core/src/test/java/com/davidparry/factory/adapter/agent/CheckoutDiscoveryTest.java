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

/** A server that was not found is looked up again on the next call. */
class CheckoutDiscoveryTest {

    @Test
    void aMissingServerIsLookedUpAgain() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenReturn(tools("lookup")).thenReturn(tools("clone_repository"));
        CheckoutDiscovery discovery = new CheckoutDiscovery(List.of(client));

        assertThat(discovery.git()).isNull();
        assertThat(discovery.git()).isSameAs(client);
        verify(client, times(2)).listTools();
    }

    @Test
    void aFoundServerIsKept() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenReturn(tools("repositories_for_client"));
        CheckoutDiscovery discovery = new CheckoutDiscovery(List.of(client));

        assertThat(discovery.client()).isSameAs(client);
        assertThat(discovery.client()).isSameAs(client);
        verify(client, times(1)).listTools();
    }

    private static ListToolsResult tools(String name) {
        return new ListToolsResult(List.of(Tool.builder(name).description(name).inputSchema(Map.of("type", "object"))
                .build()), null);
    }
}
