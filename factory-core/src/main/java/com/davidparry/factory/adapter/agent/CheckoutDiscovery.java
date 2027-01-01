package com.davidparry.factory.adapter.agent;

import java.util.List;

import io.modelcontextprotocol.client.McpSyncClient;

/**
 * Finds the git and client MCP servers a checkout uses. A lookup that finds none is tried again
 * on the next call, so a server that was briefly down is not hidden for the rest of the run.
 */
final class CheckoutDiscovery {

    private final List<McpSyncClient> clients;

    private McpSyncClient git;

    private McpSyncClient client;

    CheckoutDiscovery(List<McpSyncClient> clients) {
        this.clients = List.copyOf(clients);
    }

    McpSyncClient git() {
        if (this.git == null) {
            this.git = McpServers.find(this.clients, "clone_repository");
        }
        return this.git;
    }

    McpSyncClient client() {
        if (this.client == null) {
            this.client = McpServers.find(this.clients, "repositories_for_client");
        }
        return this.client;
    }
}
