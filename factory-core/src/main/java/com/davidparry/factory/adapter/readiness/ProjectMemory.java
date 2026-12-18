package com.davidparry.factory.adapter.readiness;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.domain.testing.ProjectFacts;

/**
 * The long-term record of how a repository builds and tests: one pinned semantic proposition per
 * repository on the application context, with the subject {@code toolchain:<url>}, holding the facts
 * the spec server's {@code project_inspect} read and the fingerprint of the build files they were
 * read from. Facts that read the same as the active record are not stored again; a changed build file,
 * as after the setup step adds Cucumber, changes the fingerprint, and the new record supersedes the
 * active one. Two repositories whose facts read almost alike can contradict each other's record under
 * the admission policy's similar-question rule; the steps work from the facts each run reads onto the
 * board, so the record only informs later prompts.
 */
public final class ProjectMemory {

    /** The inspection states the record, not a model. */
    static final String PRODUCER = Producer.source("project-inspect").toString();

    private final PropositionRepository propositions;

    private final MemoryAdmissionService admissions;

    private final Clock clock;

    public ProjectMemory(PropositionRepository propositions, MemoryAdmissionService admissions, Clock clock) {
        this.propositions = propositions;
        this.admissions = admissions;
        this.clock = clock;
    }

    /** A pass that does not record a toolchain. */
    public static ProjectMemory none() {
        return new ProjectMemory(null, null, null);
    }

    /** The subject the toolchain of {@code url} is stored under. */
    public static String subject(String url) {
        return "toolchain:" + Objects.requireNonNull(url, "url");
    }

    /** The active record of {@code url}, or empty when none is stored. */
    public Optional<String> active(String url) {
        if (this.propositions == null) {
            return Optional.empty();
        }
        return this.propositions.findBySubject(RequirementsProposer.APPLICATION, subject(url)).stream()
            .filter(proposition -> proposition.status() == PropositionStatus.ACTIVE)
            .map(Proposition::text)
            .findFirst();
    }

    /**
     * Records the facts of {@code checkout} for {@code url}, unless the active record already reads
     * the same. Whether a record was stored.
     */
    public boolean remember(BoardView board, String url, ProjectFacts.Checkout checkout) {
        if (this.propositions == null || url == null || url.isBlank()) {
            return false;
        }
        String text = text(checkout);
        if (active(url).filter(text::equals).isPresent()) {
            return false;
        }
        Instant now = this.clock.instant();
        long sequence = Math.max(1, board.entries(MemoryId.PROJECT).stream().mapToLong(entry -> entry.sequence()).max()
            .orElse(1));
        Proposition proposition = Proposition.stated(RequirementsProposer.APPLICATION, subject(url), text,
                KnowledgeType.SEMANTIC, 1.0, 1.0, 0, true, new SourceRef(board.work(), sequence), PRODUCER, now)
            .withAuthority(Authority.AGENT_OBSERVATION);
        this.admissions.admit(proposition, now);
        return true;
    }

    /** What is stored for {@code checkout}: how it builds and tests, and the fingerprint that was read at. */
    static String text(ProjectFacts.Checkout checkout) {
        return "How this product builds and tests, read at build fingerprint " + checkout.fingerprint() + ":\n"
                + new ProjectFacts(List.of(checkout)).text();
    }
}
