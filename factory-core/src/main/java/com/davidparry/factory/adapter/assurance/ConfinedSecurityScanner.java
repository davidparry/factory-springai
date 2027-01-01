package com.davidparry.factory.adapter.assurance;

import java.nio.file.Path;
import java.util.List;

import io.modelcontextprotocol.client.McpSyncClient;

import com.davidparry.factory.adapter.agent.StdioSpecClient;
import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.adapter.readiness.ProjectCalls;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityScanner;

/**
 * Standalone security review of one repository. The location is confined the same way
 * {@link ApplicationSources} confines an application, then {@code security_inspect} runs on a spec
 * server rooted there. A refused location is an {@link IllegalArgumentException}.
 */
public final class ConfinedSecurityScanner implements SecurityScanner {

    private final ApplicationSources sources;

    private final Servers servers;

    public ConfinedSecurityScanner(ApplicationSources sources, StdioSpecClient spec) {
        this(sources, spec::open);
    }

    ConfinedSecurityScanner(ApplicationSources sources, Servers servers) {
        this.sources = sources;
        this.servers = servers;
    }

    @Override
    public SecurityEvidence scan(String repository) {
        Path directory = this.sources.directory(repository);
        McpSyncClient client = null;
        try {
            client = this.servers.open(directory);
            return ProjectCalls.security(client, directory.getFileName().toString(), AgentId.SECURITY_REVIEW,
                    AgentObserver.none());
        }
        catch (IllegalArgumentException | IllegalStateException ex) {
            return new SecurityEvidence("Not scanned: " + message(ex), List.of());
        }
        finally {
            close(client);
        }
    }

    private static String message(RuntimeException ex) {
        String text = ex.getMessage();
        return text == null || text.isBlank() ? ex.getClass().getSimpleName() : text;
    }

    private static void close(McpSyncClient client) {
        if (client == null) {
            return;
        }
        try {
            client.close();
        }
        catch (RuntimeException ignored) {
            // The scan result is the one the caller sees.
        }
    }

    /** Opens a spec server on {@code directory}. */
    @FunctionalInterface
    interface Servers {

        McpSyncClient open(Path directory);
    }
}
