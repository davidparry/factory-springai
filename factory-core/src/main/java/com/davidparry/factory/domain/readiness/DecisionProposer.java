package com.davidparry.factory.domain.readiness;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposer;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;

/**
 * The work's newest readiness verdict becomes an EPISODIC proposition that fades: it records what
 * was decided, which matters less as the product moves on. Its subject is the work, so a later
 * verdict on the same work supersedes it. It is an {@link Authority#AGENT_OBSERVATION}, and every
 * verdict one agent gives on one work shares an origin group, so judging the same work again is not
 * independent evidence.
 */
public final class DecisionProposer implements Proposer {

    private final LongTermSettings settings;

    public DecisionProposer(LongTermSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @Override
    public List<Proposition> propose(BoardView board, ContextId context, Instant now) {
        List<MemoryEntry> verdicts = board.entries(MemoryId.DECISIONS, ReadinessVerdict.class).stream()
                .filter(entry -> entry.producer().kind() == Producer.Kind.AGENT)
                .toList();
        if (verdicts.isEmpty()) {
            return List.of();
        }
        MemoryEntry newest = verdicts.getLast();
        ReadinessVerdict verdict = board.decode(newest, ReadinessVerdict.class);
        SourceRef source = new SourceRef(board.work(), newest.sequence(),
                newest.producer() + " on " + board.work().value());
        return List.of(Proposition.stated(context, "readiness:" + board.work().value(), describe(board, verdict),
                KnowledgeType.EPISODIC, Math.clamp(verdict.confidence(), 0.0, 1.0), this.settings.decisionImportance(),
                this.settings.decisionDecay(), false, source, newest.producer().toString(), now)
                .withAuthority(Authority.AGENT_OBSERVATION));
    }

    private static String describe(BoardView board, ReadinessVerdict verdict) {
        String text = String.format(Locale.ROOT, "Requirements %s were judged %s with confidence %.2f",
                board.work().value(), verdict.status(), verdict.confidence());
        return verdict.missing().isEmpty() ? text + "." : text + "; missing: " + String.join(", ", verdict.missing()) + ".";
    }
}
