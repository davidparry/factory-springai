package com.davidparry.factory.domain.agent;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Turns long-term propositions into optional prompt candidates {@code p<id>} under the
 * {@code long-term} heading, and candidate ids back into proposition ids.
 */
public final class LongTermCandidates {

    public static final String SECTION = "long-term";

    public static final String PREFIX = "p";

    private LongTermCandidates() {
    }

    /** One optional candidate per proposition, so the board's own memory is cut later than these. */
    public static List<ContextCandidate> of(List<Proposition> propositions, TokenEstimator estimator) {
        return propositions.stream().map(proposition -> of(proposition, estimator)).toList();
    }

    /** The optional candidate for {@code proposition}. */
    public static ContextCandidate of(Proposition proposition, TokenEstimator estimator) {
        return new ContextCandidate(PREFIX + proposition.id(), SECTION, proposition.text(), ReadPriority.OPTIONAL, 0,
                estimator.estimate(proposition.text()) + 2);
    }

    /**
     * The proposition ids among these candidate ids; board entries and ids that are not
     * {@code p} followed by a GUID are skipped.
     */
    public static List<UUID> propositionIds(Collection<String> candidateIds) {
        return candidateIds.stream()
                .filter(id -> id.startsWith(PREFIX))
                .map(id -> id.substring(PREFIX.length()))
                .map(LongTermCandidates::guid)
                .filter(Objects::nonNull)
                .toList();
    }

    private static UUID guid(String text) {
        try {
            return UUID.fromString(text);
        }
        catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
