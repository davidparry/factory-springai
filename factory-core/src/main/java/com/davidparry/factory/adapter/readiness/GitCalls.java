package com.davidparry.factory.adapter.readiness;

import java.util.Map;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Content;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;

/**
 * Calls {@code clone_repository} on the local git MCP server, through {@link McpCalls}. The server
 * chooses the directory from the session id. A refused URL becomes an
 * {@link IllegalArgumentException} whose message is the clarification the run asks.
 */
public final class GitCalls {

    private GitCalls() {
    }

    public static String clone(McpSyncClient client, String url, String session, AgentId step,
            AgentObserver observer) {
        CallToolResult result = McpCalls.call(client, new CallToolRequest("clone_repository",
                Map.of("url", url, "session", session)), step, observer);
        if (Boolean.TRUE.equals(result.isError()) || text(result).isBlank()) {
            String message = text(result);
            throw new IllegalArgumentException(message.isBlank() ? "The repository could not be checked out." : message);
        }
        return text(result);
    }

    public static String text(CallToolResult result) {
        if (result.content() == null || result.content().isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Content content : result.content()) {
            if (content instanceof TextContent text) {
                if (!out.isEmpty()) {
                    out.append('\n');
                }
                out.append(text.text());
            }
        }
        return out.toString();
    }
}
