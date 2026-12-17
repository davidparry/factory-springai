package com.davidparry.factory.domain.readiness;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposer;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * A READY verdict's requirements become a pinned SEMANTIC proposition with the authority of an
 * {@link Authority#ACCEPTED_REQUIREMENT}: they are a fact about the application, and they do not
 * fade the way the verdict's episodic note does. The subject is the work, so a later acceptance of
 * the same work supersedes it. The text is the requirements document the next stage reads.
 */
public final class RequirementsProposer implements Proposer {

    /** The context that holds the application's requirements, whichever run accepted them. */
    public static final ContextId APPLICATION = new ContextId("application");

    private static final String PRODUCER = Producer.agent("readiness").toString();

    private final String project;

    public RequirementsProposer(String project) {
        if (project == null || project.isBlank()) {
            throw new IllegalArgumentException("A requirements catalog needs a project");
        }
        this.project = project.strip();
    }

    @Override
    public List<Proposition> propose(BoardView board, ContextId context, Instant now) {
        return RequirementsCatalog.accepted(board, this.project)
                .map(accepted -> List.of(work(board.work(), context, accepted, now)))
                .orElse(List.of());
    }

    /** The whole file, one proposition, so the application remembers every accepted entry. */
    public static Proposition application(WorkId work, RequirementsCatalog catalog, long sequence, Instant now) {
        return stated(APPLICATION, "requirements", catalog.toJson(), work, sequence, now);
    }

    /** This work's accepted entries. */
    public static Proposition work(WorkId work, ContextId context, RequirementsCatalog.Accepted accepted, Instant now) {
        return stated(context, "requirements:" + work.value(), accepted.catalog().toJson(), work, accepted.sequence(),
                now);
    }

    private static Proposition stated(ContextId context, String subject, String text, WorkId work, long sequence,
            Instant now) {
        return Proposition.stated(Objects.requireNonNull(context, "context"), subject, text, KnowledgeType.SEMANTIC,
                1.0, 1.0, 0, true, new SourceRef(work, sequence), PRODUCER, now)
                .withAuthority(Authority.ACCEPTED_REQUIREMENT);
    }
}
