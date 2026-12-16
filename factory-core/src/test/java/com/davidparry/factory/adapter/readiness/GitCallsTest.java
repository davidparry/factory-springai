package com.davidparry.factory.adapter.readiness;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Content;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GitCallsTest {

    @Test
    void aSuccessfulCloneReturnsTheServerTextAndIsCountedUnderItsStep() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(result(false, new TextContent("Checked out")));
        RecordingAgentObserver observer = new RecordingAgentObserver();

        assertThat(GitCalls.clone(client, "https://github.com/davidparry/petstore-factory", "session",
                AgentId.REQUIREMENTS_CATALOG, observer)).isEqualTo("Checked out");
        assertThat(observer.mcpCalls()).containsExactly("requirements.catalog/clone_repository/traced");
        assertThat(observer.mcpTimes()).isEqualTo(observer.mcpCalls());
    }

    @Test
    void anErrorOrAnEmptyResultBecomesAClarification() {
        McpSyncClient client = mock(McpSyncClient.class);
        CallToolResult noContent = mock(CallToolResult.class);
        when(noContent.isError()).thenReturn(false);
        when(noContent.content()).thenReturn(null);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(result(true, new TextContent("not public")))
                .thenReturn(result(true)).thenReturn(noContent).thenReturn(result(false, mock(Content.class)));

        assertThatThrownBy(() -> clone(client, "https://github.com/acme/widget"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("not public");
        assertThatThrownBy(() -> clone(client, "https://github.com/acme/widget"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository could not be checked out.");
        assertThatThrownBy(() -> clone(client, "https://github.com/acme/widget"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository could not be checked out.");
        assertThatThrownBy(() -> clone(client, "https://github.com/acme/widget"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("The repository could not be checked out.");
    }

    @Test
    void everyTextPartOfAResultIsReadAndJoinedByALine() {
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.callTool(any(CallToolRequest.class))).thenReturn(
                result(false, new TextContent("Checked out petstore-factory"), mock(Content.class),
                        new TextContent("on trunk")));

        assertThat(clone(client, "https://github.com/davidparry/petstore-factory"))
                .isEqualTo("Checked out petstore-factory\non trunk");
    }

    private static String clone(McpSyncClient client, String url) {
        return GitCalls.clone(client, url, "session", AgentId.ARCHITECTURE_SURVEY, AgentObserver.none());
    }

    private static CallToolResult result(boolean error, Content... content) {
        return new CallToolResult(List.of(content), error, null, Map.of());
    }
}
