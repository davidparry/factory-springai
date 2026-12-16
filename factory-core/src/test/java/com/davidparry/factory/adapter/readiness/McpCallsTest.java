package com.davidparry.factory.adapter.readiness;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpCallsTest {

    private static final CallToolRequest LOOKUP = new CallToolRequest("repositories_for_client",
            Map.of("clientId", "CL:01"));

    @Test
    void anAnsweredCallIsTracedAndAnErrorOrAThrowIsFailedEachCountedAndTimedUnderItsStep() {
        McpSyncClient client = mock(McpSyncClient.class);
        CallToolResult answered = new CallToolResult(List.of(new TextContent("ok")), false, null, Map.of());
        CallToolResult unmarked = new CallToolResult(List.of(new TextContent("ok")), null, null, Map.of());
        CallToolResult refused = new CallToolResult(List.of(new TextContent("no")), true, null, Map.of());
        when(client.callTool(any(CallToolRequest.class))).thenReturn(answered, unmarked, refused)
                .thenThrow(new IllegalStateException("server gone"));
        RecordingAgentObserver observer = new RecordingAgentObserver();

        assertThat(McpCalls.call(client, LOOKUP, AgentId.READINESS, observer)).isSameAs(answered);
        assertThat(McpCalls.call(client, LOOKUP, AgentId.READINESS, observer)).isSameAs(unmarked);
        assertThat(McpCalls.call(client, LOOKUP, AgentId.ARCHITECTURE_SURVEY, observer)).isSameAs(refused);
        assertThatThrownBy(() -> McpCalls.call(client, LOOKUP, AgentId.REQUIREMENTS_CATALOG, observer))
                .isInstanceOf(IllegalStateException.class).hasMessage("server gone");

        assertThat(observer.mcpCalls()).containsExactly("readiness/repositories_for_client/traced",
                "readiness/repositories_for_client/traced", "architecture.survey/repositories_for_client/failed",
                "requirements.catalog/repositories_for_client/failed");
        assertThat(observer.mcpTimes()).isEqualTo(observer.mcpCalls());
    }

    @Test
    void aCallNeedsTheStepItServesAndAnObserverBeforeItIsSent() {
        McpSyncClient client = mock(McpSyncClient.class);

        assertThatThrownBy(() -> McpCalls.call(client, LOOKUP, null, AgentObserver.none()))
                .isInstanceOf(NullPointerException.class).hasMessage("step");
        assertThatThrownBy(() -> McpCalls.call(client, LOOKUP, AgentId.READINESS, null))
                .isInstanceOf(NullPointerException.class).hasMessage("observer");
        verifyNoInteractions(client);
    }
}
