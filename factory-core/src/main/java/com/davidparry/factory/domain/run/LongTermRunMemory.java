package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.ConsolidationPass;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposer;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

/**
 * When a run completes, proposes what it learned to each of its contexts, passes the proposals
 * through the {@link AdmissionGates}, runs the {@link ConsolidationPass}, then sweeps the contexts:
 * an active, unpinned proposition whose effective confidence fell below the {@code stale-below}
 * setting is marked STALE. Nothing is deleted. Each context is worked on under its
 * {@link ContextLocks lock}, because the gates decide from what the context already holds.
 */
public final class LongTermRunMemory implements RunMemory {

    private final PropositionRepository repository;

    private final List<Proposer> proposers;

    private final AdmissionGates gates;

    private final ConsolidationPass consolidation;

    private final ContextLocks locks;

    private final LongTermSettings settings;

    private final Clock clock;

    public LongTermRunMemory(PropositionRepository repository, List<Proposer> proposers, AdmissionGates gates,
            ConsolidationPass consolidation, ContextLocks locks, LongTermSettings settings, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.proposers = List.copyOf(proposers);
        this.gates = Objects.requireNonNull(gates, "gates");
        this.consolidation = Objects.requireNonNull(consolidation, "consolidation");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void completed(RunBoard board, List<ContextId> contexts) {
        Instant now = this.clock.instant();
        for (ContextId context : contexts) {
            this.locks.withLock(context, () -> {
                for (Proposer proposer : this.proposers) {
                    proposer.propose(board.view(), context, now).forEach(proposal -> this.gates.admit(proposal, now));
                }
                this.consolidation.consolidate(context, now);
                sweep(context, now);
            });
        }
    }

    /**
     * Marks STALE every active, unpinned proposition of {@code context} whose effective confidence
     * at {@code now} is below the {@code stale-below} setting.
     *
     * @return how many propositions were marked STALE
     */
    public int sweep(ContextId context, Instant now) {
        PropositionQuery active = PropositionQuery.forContext(context)
                .withStatuses(EnumSet.of(PropositionStatus.ACTIVE))
                .withLimit(Integer.MAX_VALUE);
        int marked = 0;
        for (Proposition proposition : this.repository.query(active, now)) {
            if (!proposition.pinned() && proposition.effectiveConfidence(now) < this.settings.staleBelow()) {
                this.repository.save(proposition.withStatus(PropositionStatus.STALE));
                marked++;
            }
        }
        return marked;
    }
}
