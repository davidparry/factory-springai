package com.davidparry.factory.domain.agent;

import java.util.Objects;

/** A candidate a {@link CandidateSource} offers, with the traits the {@link EligibilityPolicy} reads. */
public record OfferedCandidate(ContextCandidate candidate, CandidateTraits traits) {

    public OfferedCandidate {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(traits, "traits");
    }
}
