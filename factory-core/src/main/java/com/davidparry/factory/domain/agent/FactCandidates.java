package com.davidparry.factory.domain.agent;

import java.util.Collection;
import java.util.Objects;

import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.longterm.PropositionStatus;

/**
 * Offers the facts an agent's long-term reference puts in the prompt up front, from each context
 * the work runs in, as optional candidates under the {@code long-term} heading, staged when the
 * reference is. The facts an answered call was shown are marked as accessed.
 */
public final class FactCandidates implements CandidateSource {

    private final LongTermMemory memory;

    public FactCandidates(LongTermMemory memory) {
        this.memory = Objects.requireNonNull(memory, "memory");
    }

    @Override
    public CandidateOffer offer(MemoryQuery query) {
        LongTermReference reference = query.spec().longTerm();
        if (reference == null) {
            return CandidateOffer.none();
        }
        return CandidateOffer.of(this.memory.eager(reference, query.contexts()).stream()
                .map(fact -> new OfferedCandidate(LongTermCandidates.of(fact, query.estimator()),
                        CandidateTraits.fact(fact.context().value(), fact.status() == PropositionStatus.ACTIVE)))
                .toList()).withStaged(reference.staged());
    }

    @Override
    public void shown(Collection<String> ids) {
        this.memory.shown(LongTermCandidates.propositionIds(ids));
    }
}
