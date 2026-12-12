package com.davidparry.factory.adapter.readiness;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.ArchitectureArea;
import com.davidparry.factory.domain.readiness.ArchitectureLayout;
import com.davidparry.factory.domain.readiness.ArchitectureRecord;
import com.davidparry.factory.domain.readiness.AreaBrief;
import com.davidparry.factory.domain.readiness.RequirementsProposer;

/**
 * The long-term picture of a repository. The rollup's subject is {@code architecture:<url>} and an
 * area's is {@code architecture:<url>#<areaId>}, both pinned semantic propositions on the
 * application context. A later statement on the same subject supersedes the active one. An area
 * whose source hash still matches is returned as stored. A changed area is written again, and the
 * rollup's understanding hash is rewritten over the narrative and every stored brief.
 */
public final class ArchitectureMemory {

    static final String PRODUCER = Producer.agent("architecture.survey").toString();

    private final PropositionRepository propositions;

    private final AdmissionGates gates;

    private final ContextLocks locks;

    private final Clock clock;

    public ArchitectureMemory(PropositionRepository propositions, AdmissionGates gates, ContextLocks locks, Clock clock) {
        this.propositions = propositions;
        this.gates = gates;
        this.locks = locks;
        this.clock = clock;
    }

    /** A pass that does not record an architecture. */
    public static ArchitectureMemory none() {
        return new ArchitectureMemory(null, null, null, null);
    }

    /** The active rollup of {@code url}, or empty when none is stored. */
    public Optional<ArchitectureRecord> active(String url) {
        return activeText(ArchitectureRecord.subject(url)).map(ArchitectureRecord::parse);
    }

    /** The active brief of one area, or empty when none is stored. */
    public Optional<AreaBrief> activeArea(String url, String areaId) {
        return activeText(ArchitectureRecord.subject(url, areaId)).map(AreaBrief::parse);
    }

    /** Records {@code record}, superseding an active rollup of the same repository. */
    public void pin(BoardView board, ArchitectureRecord record) {
        if (this.propositions == null) {
            return;
        }
        admit(board, ArchitectureRecord.subject(record.url()), record.text());
    }

    /**
     * The brief of {@code areaId} when its source hash still matches {@code sourceHash}. Otherwise
     * {@code excerpt} is stored, the rollup's understanding hash is rewritten, and that excerpt is
     * returned.
     */
    public String recall(BoardView board, String url, String areaId, String sourceHash, String excerpt) {
        String text = excerpt == null ? "" : excerpt;
        if (this.propositions == null) {
            return text;
        }
        Optional<AreaBrief> stored = activeArea(url, areaId);
        if (stored.isPresent() && stored.get().sourceHash().equals(sourceHash)) {
            return stored.get().text();
        }
        AreaBrief brief = new AreaBrief(url, areaId, sourceHash, text);
        admit(board, ArchitectureRecord.subject(url, areaId), brief.stored());
        active(url).ifPresent(record -> pin(board, withUnderstanding(record, brief)));
        return text;
    }

    private ArchitectureRecord withUnderstanding(ArchitectureRecord record, AreaBrief fresh) {
        List<AreaBrief> briefs = new ArrayList<>();
        for (ArchitectureArea area : record.areas()) {
            if (area.id().equals(fresh.id())) {
                briefs.add(fresh);
                continue;
            }
            activeArea(record.url(), area.id()).filter(stored -> stored.sourceHash().equals(area.sourceHash()))
                    .ifPresent(briefs::add);
        }
        String hash = ArchitectureLayout.understanding(record.narrative(), briefs);
        return new ArchitectureRecord(record.url(), record.clientId(), record.commit(), record.fingerprint(), hash,
                record.narrative(), record.areas());
    }

    private void admit(BoardView board, String subject, String text) {
        Instant now = this.clock.instant();
        long sequence = Math.max(1, boardHead(board));
        Proposition proposition = Proposition.stated(RequirementsProposer.APPLICATION, subject, text, KnowledgeType.SEMANTIC,
                1.0, 1.0, 0, true, new SourceRef(board.work(), sequence), PRODUCER, now);
        this.locks.withLock(RequirementsProposer.APPLICATION, () -> this.gates.admit(proposition, now));
    }

    private Optional<String> activeText(String subject) {
        if (this.propositions == null) {
            return Optional.empty();
        }
        return this.propositions.findBySubject(RequirementsProposer.APPLICATION, subject).stream()
                .filter(proposition -> proposition.status() == PropositionStatus.ACTIVE)
                .map(Proposition::text)
                .findFirst();
    }

    private static long boardHead(BoardView board) {
        return board.entries(MemoryId.REQUIREMENTS).stream().mapToLong(entry -> entry.sequence()).max().orElse(1);
    }
}
