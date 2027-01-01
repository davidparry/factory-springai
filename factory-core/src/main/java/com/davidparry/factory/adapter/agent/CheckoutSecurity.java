package com.davidparry.factory.adapter.agent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.modelcontextprotocol.client.McpSyncClient;

import com.davidparry.factory.adapter.readiness.ProjectCalls;
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityFinding;

/**
 * The deterministic security evidence of each checkout, read through {@code security_inspect} on its
 * spec server. A missing server or a refusal is a note in the summary, never an exception.
 */
final class CheckoutSecurity {

    private static final String NO_SERVER = "its spec server did not start";

    private CheckoutSecurity() {
    }

    static SecurityEvidence of(List<Path> checkouts, SpecSessions spec, AgentObserver observer) {
        if (checkouts.isEmpty()) {
            return SecurityEvidence.NONE;
        }
        List<String> notes = new ArrayList<>();
        List<SecurityFinding> findings = new ArrayList<>();
        for (Path checkout : checkouts) {
            String repository = checkout.getFileName().toString();
            Optional<McpSyncClient> server = spec.client(checkout);
            if (server.isEmpty()) {
                notes.add(repository + ": Not scanned: " + spec.require(checkout).orElse(NO_SERVER));
                continue;
            }
            try {
                SecurityEvidence one = ProjectCalls.security(server.get(), repository, AgentId.SECURITY_REVIEW,
                        observer);
                notes.add(repository + ": " + one.summary());
                findings.addAll(one.findings());
            }
            catch (SpecCalls.Refused ex) {
                notes.add(repository + ": Not scanned: " + ex.getMessage());
            }
        }
        return new SecurityEvidence(String.join("\n", notes), findings);
    }
}
