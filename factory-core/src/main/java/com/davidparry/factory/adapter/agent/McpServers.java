package com.davidparry.factory.adapter.agent;

import java.util.List;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.Tool;

/**
 * Finds one MCP server by a tool it lists. A server that fails to list its tools is asked once
 * more, so a transient failure does not hide it for the rest of the run.
 */
final class McpServers {

    private static final int TRIES = 2;

    private McpServers() {
    }

    /** The first client that lists {@code tool}, or {@code null} when none does. */
    static McpSyncClient find(List<McpSyncClient> clients, String tool) {
        for (McpSyncClient client : clients) {
            if (lists(client, tool)) {
                return client;
            }
        }
        return null;
    }

    private static boolean lists(McpSyncClient client, String tool) {
        int attempt = 0;
        while (true) {
            try {
                return client.listTools().tools().stream().map(Tool::name).anyMatch(tool::equals);
            }
            catch (RuntimeException ex) {
                attempt++;
                if (attempt >= TRIES) {
                    return false;
                }
            }
        }
    }
}
