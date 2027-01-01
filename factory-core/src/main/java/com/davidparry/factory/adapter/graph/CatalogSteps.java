package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.List;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.RunBoard;

/** The catalog and technical writes a pass records into the checkouts before the attempt succeeds. */
final class CatalogSteps {

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final List<ContextId> targets;

    CatalogSteps(GraphRunDriver.Wiring wiring, RunBoard board, List<ContextId> targets) {
        this.wiring = wiring;
        this.board = board;
        this.targets = targets;
    }

    /**
     * Writes a catalog or technical reply into the checkouts' spec catalogs, and the technical design
     * into their design directories, ending with what the design review rounds found, before the
     * attempt is recorded as succeeded, so a write the spec server refuses fails the attempt. The asks
     * the catalog step wrote; none for any other reply.
     */
    List<String> write(Object value) {
        if (value instanceof CatalogDraft draft) {
            return this.wiring.repositories().write(this.board.view(), draft);
        }
        if (value instanceof TechnicalDesign design) {
            List<SessionRepositories.TechnicalRequirement> requirements = new ArrayList<>();
            for (TechnicalDesign.Requirement requirement : design.requirements()) {
                requirements.add(new SessionRepositories.TechnicalRequirement(requirement.title(), requirement.story(),
                        requirement.given(), requirement.when(), requirement.then()));
            }
            this.wiring.repositories().acceptDesign(this.board.view(), design.design(), requirements);
            List<String> found = FactoryRoute.designFindings(this.board).stream().map(FactoryRoute.DesignFinding::line)
                    .toList();
            if (!found.isEmpty()) {
                this.wiring.repositories().recordReview(this.board.view(), found);
            }
        }
        return List.of();
    }

    /**
     * Records the asks the catalog step wrote, in place of those of an earlier pass, and the name and
     * version of the spec server that wrote them, then posts its criteria and records the catalog.
     */
    void accept(CatalogDraft draft, List<String> asks) {
        if (!asks.isEmpty() || this.board.view().latest(MemoryId.ASKS, String.class).isPresent()) {
            this.board.recordAsks(asks);
        }
        String release = this.wiring.repositories().release();
        if (!asks.isEmpty() && !release.isBlank()) {
            this.board.recordSpecRelease(release);
        }
        List<String> lines = new ArrayList<>(this.wiring.repositories().criteria(this.board.view()));
        if (lines.isEmpty()) {
            lines.addAll(draft.lines());
        }
        String latest = this.board.requirements().orElse("");
        StringBuilder added = new StringBuilder();
        for (String line : lines) {
            String posted = line.strip();
            if (!posted.isEmpty() && !latest.contains(posted)) {
                added.append(posted).append('\n');
            }
        }
        if (!added.isEmpty()) {
            this.board.appendAtHead(Producer.agent(AgentId.REQUIREMENTS_CATALOG.value()),
                    List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", latest + "\n" + added)));
        }
        this.wiring.requirements().accepted(this.board.view(), this.targets);
        this.wiring.repositories().remember(this.board.view());
    }
}
