package com.davidparry.factory.domain.agent;

import java.util.List;

/**
 * What one {@link CandidateSource} offers a call: its candidates, in the order it ranks them.
 *
 * @param generation the board sequence of the newest session projection the candidates were read
 *        through, 0 when none was
 * @param staged whether they come from a pack block marked {@code staged}, which only the prompts of
 *        the agents a {@link MemoryRollout} names hold
 */
public record CandidateOffer(List<OfferedCandidate> candidates, long generation, boolean staged) {

    public CandidateOffer {
        candidates = List.copyOf(candidates);
        if (generation < 0) {
            throw new IllegalArgumentException("A session generation is a board sequence, not " + generation);
        }
    }

    /** Candidates from a block every agent's prompt reads. */
    public CandidateOffer(List<OfferedCandidate> candidates, long generation) {
        this(candidates, generation, false);
    }

    /** Candidates read through no projection. */
    public static CandidateOffer of(List<OfferedCandidate> candidates) {
        return new CandidateOffer(candidates, 0);
    }

    public static CandidateOffer none() {
        return of(List.of());
    }

    /** The same candidates, from a staged block when {@code staged}. */
    public CandidateOffer withStaged(boolean staged) {
        return new CandidateOffer(this.candidates, this.generation, staged);
    }
}
