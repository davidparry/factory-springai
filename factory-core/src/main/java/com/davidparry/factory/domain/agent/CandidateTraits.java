package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * What the {@link EligibilityPolicy} knows about a memory before it competes for room in a prompt:
 * whose it is, whether it still holds, what a prompt may use it for, and the contract it was
 * written under.
 *
 * @param scope the context the memory belongs to, or {@code null} for memory no context holds: the
 *        work's own board, or an episode, which its project and agent scope instead
 * @param contractVersion the agent contract it was written under, or {@code null} for any
 */
public record CandidateTraits(String scope, Lifecycle lifecycle, Effect effect, Integer contractVersion) {

    public CandidateTraits {
        Objects.requireNonNull(lifecycle, "lifecycle");
        Objects.requireNonNull(effect, "effect");
    }

    /** A board entry: the work's own, current, context for the response under any contract. */
    public static CandidateTraits board() {
        return new CandidateTraits(null, Lifecycle.CURRENT, Effect.RESPONSE_CONTEXT, null);
    }

    /** A fact from {@code context}: context for the response under any contract, retired unless {@code current}. */
    public static CandidateTraits fact(String context, boolean current) {
        return new CandidateTraits(Objects.requireNonNull(context, "context"),
                current ? Lifecycle.CURRENT : Lifecycle.RETIRED, Effect.RESPONSE_CONTEXT, null);
    }

    /** Whether a memory still holds. */
    public enum Lifecycle {

        /** It still holds. */
        CURRENT,

        /** Replaced, contradicted, contested, stale or withdrawn: it no longer holds. */
        RETIRED
    }

    /**
     * What a prompt may use a memory for. No confidence turns one effect into another: only a
     * profile states policy.
     */
    public enum Effect {

        /** Context the agent weighs while it answers, such as a board entry or a fact. */
        RESPONSE_CONTEXT,

        /** Advice drawn from earlier work, such as an episode's lesson, for agents whose pack reads episodes. */
        RECOMMENDATION,

        /** Policy the agent must follow. A profile states it, so no memory may. */
        APPROVED_POLICY
    }
}
