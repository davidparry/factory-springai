package com.davidparry.factory.adapter.readiness;

import java.util.Map;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;

/**
 * Calls {@code repositories_for_client} on the local client MCP server. The reply is the project
 * URLs, one per line, or a sentence when the client id maps to none.
 */
public final class ClientCalls {

    private ClientCalls() {
    }

    public static String repositories(McpSyncClient client, String clientId) {
        return GitCalls.text(client.callTool(new CallToolRequest("repositories_for_client",
                Map.of("clientId", clientId))));
    }
}
