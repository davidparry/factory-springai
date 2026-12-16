package com.davidparry.factory.adapter.readiness;

import java.util.Map;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;

/**
 * Calls {@code repositories_for_client} on the local client MCP server, through {@link McpCalls}.
 * The reply is the project URLs, one per line, or a sentence when the client id maps to none. A
 * reply the server marks as an error is not a list of projects, whatever URLs its text names, so
 * it becomes an {@link IllegalStateException}.
 */
public final class ClientCalls {

    private ClientCalls() {
    }

    public static String repositories(McpSyncClient client, String clientId, AgentId step, AgentObserver observer) {
        CallToolResult result = McpCalls.call(client, new CallToolRequest("repositories_for_client",
                Map.of("clientId", clientId)), step, observer);
        if (Boolean.TRUE.equals(result.isError())) {
            String message = GitCalls.text(result);
            throw new IllegalStateException(message.isBlank() ? "The client server could not list the projects."
                    : message);
        }
        return GitCalls.text(result);
    }
}
