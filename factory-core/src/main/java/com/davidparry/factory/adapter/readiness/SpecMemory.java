package com.davidparry.factory.adapter.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.RequirementsProposer;
import com.davidparry.factory.domain.readiness.SpecCheckpoint;
import com.davidparry.factory.domain.readiness.SpecCheckpoint.Point;

/**
 * The long-term record of a checkout's spec catalog. The subject is {@code spec:<repository>} on
 * the application context. A later acceptance of the same subject supersedes the active record,
 * and the superseded one stays stored. When the files on disk, the root and every file it
 * includes, no longer match the active content hash, the catalog step asks instead of writing.
 */
public final class SpecMemory {

    static final String PRODUCER = Producer.agent("requirements.catalog").toString();

    private final PropositionRepository propositions;

    private final AdmissionGates gates;

    private final ContextLocks locks;

    private final Clock clock;

    public SpecMemory(PropositionRepository propositions, AdmissionGates gates, ContextLocks locks, Clock clock) {
        this.propositions = propositions;
        this.gates = gates;
        this.locks = locks;
        this.clock = clock;
    }

    /** A pass that does not record a spec. */
    public static SpecMemory none() {
        return new SpecMemory(null, null, null, null);
    }

    /**
     * The clarification to ask when {@code catalog} differs from the active record. Empty when
     * there is no file, no record, or the bytes still match.
     */
    public Optional<String> drift(String repository, Path catalog) {
        if (this.propositions == null || !Files.isRegularFile(catalog)) {
            return Optional.empty();
        }
        Optional<Proposition> active = active(subject(repository));
        if (active.isEmpty()) {
            return Optional.empty();
        }
        Point recorded = SpecCheckpoint.parse(active.get().text());
        String hash = hash(catalog);
        if (hash.equals(recorded.contentHash())) {
            return Optional.empty();
        }
        return Optional.of("The spec at " + catalog + " no longer matches the recorded catalog.\n"
                + "content-hash: " + recorded.contentHash() + "\n"
                + "branch: " + recorded.branch() + "\n"
                + "version: " + recorded.version() + "\n"
                + "commit: " + recorded.commit() + "\n"
                + "Restore it with git checkout of that commit on that branch.");
    }

    /**
     * Records {@code checkout}'s catalog when the file is there: its content hash, the local branch
     * {@code factory/<session>}, the next version, and the commit hash.
     */
    public void pin(BoardView board, Path checkout, String remote, String repository) {
        if (this.propositions == null) {
            return;
        }
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        if (!Files.isRegularFile(catalog)) {
            return;
        }
        String subject = subject(repository);
        int version = this.propositions.findBySubject(RequirementsProposer.APPLICATION, subject).size() + 1;
        Point point = SpecCheckpoint.commit(checkout, catalog, remote, board.work().value(), version, hash(catalog));
        Instant now = this.clock.instant();
        long sequence = Math.max(1, boardHead(board));
        Proposition proposition = Proposition.stated(RequirementsProposer.APPLICATION, subject, SpecCheckpoint.text(point),
                KnowledgeType.SEMANTIC, 1.0, 1.0, 0, true, new SourceRef(board.work(), sequence), PRODUCER, now);
        this.locks.withLock(RequirementsProposer.APPLICATION, () -> this.gates.admit(proposition, now));
    }

    private Optional<Proposition> active(String subject) {
        List<Proposition> stored = this.propositions.findBySubject(RequirementsProposer.APPLICATION, subject);
        return stored.stream().filter(proposition -> proposition.status() == PropositionStatus.ACTIVE).findFirst();
    }

    private static String subject(String repository) {
        return "spec:" + Objects.requireNonNull(repository, "repository");
    }

    private static String hash(Path catalog) {
        try {
            return SpecCheckpoint.treeHash(catalog);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not read " + catalog, ex);
        }
    }

    private static long boardHead(BoardView board) {
        return board.entries(com.davidparry.factory.domain.memory.MemoryId.REQUIREMENTS).stream()
                .mapToLong(entry -> entry.sequence())
                .max()
                .orElse(1);
    }
}
