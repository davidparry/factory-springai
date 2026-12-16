package com.davidparry.factory.adapter.readiness;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientCallsTest {

    @Test
    void theClientIdIsSentAndTheProjectUrlsComeBack() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(
                new CallToolResult(List.of(new TextContent("https://github.com/davidparry/petstore-factory")), false,
                        null, Map.of()));
        RecordingAgentObserver observer = new RecordingAgentObserver();

        assertThat(ClientCalls.repositories(client, "CL:01", AgentId.READINESS, observer))
                .isEqualTo("https://github.com/davidparry/petstore-factory");

        ArgumentCaptor<CallToolRequest> call = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(client).callTool(call.capture());
        assertThat(call.getValue().name()).isEqualTo("repositories_for_client");
        assertThat(call.getValue().arguments()).containsEntry("clientId", "CL:01");
        assertThat(observer.mcpCalls()).containsExactly("readiness/repositories_for_client/traced");
    }

    @Test
    void aReplyTheServerMarksAsAnErrorIsNotAListOfProjects() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(
                new CallToolResult(List.of(new TextContent("CL:01 may not read https://github.com/acme/widget")), true,
                        null, Map.of()),
                new CallToolResult(List.of(), true, null, Map.of()));
        RecordingAgentObserver observer = new RecordingAgentObserver();

        assertThatThrownBy(() -> ClientCalls.repositories(client, "CL:01", AgentId.READINESS, observer))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("CL:01 may not read https://github.com/acme/widget");
        assertThatThrownBy(() -> ClientCalls.repositories(client, "CL:01", AgentId.READINESS, observer))
                .isInstanceOf(IllegalStateException.class).hasMessage("The client server could not list the projects.");
        assertThat(observer.mcpCalls()).containsExactly("readiness/repositories_for_client/failed",
                "readiness/repositories_for_client/failed");
    }
}
