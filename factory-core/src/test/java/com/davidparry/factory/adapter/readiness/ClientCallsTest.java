package com.davidparry.factory.adapter.readiness;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientCallsTest {

    @Test
    void theClientIdIsSentAndTheProjectUrlsComeBack() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(org.mockito.ArgumentMatchers.any(CallToolRequest.class))).thenReturn(
                new CallToolResult(List.of(new TextContent("https://github.com/davidparry/petstore-factory")), false,
                        null, Map.of()));

        assertThat(ClientCalls.repositories(client, "CL:01"))
                .isEqualTo("https://github.com/davidparry/petstore-factory");

        ArgumentCaptor<CallToolRequest> call = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(client).callTool(call.capture());
        assertThat(call.getValue().name()).isEqualTo("repositories_for_client");
        assertThat(call.getValue().arguments()).containsEntry("clientId", "CL:01");
    }
}
