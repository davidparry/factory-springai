package com.davidparry.factory.domain.longterm;

import java.util.Objects;

/**
 * How much a statement counts when it disagrees with another under the same {@link FactKey},
 * weakest first. Under a {@link FactAdmissionPolicy} a statement replaces the active one only with
 * at least its authority; a weaker one is kept beside it as {@link PropositionStatus#CONTESTED}.
 * Pinning only keeps a proposition from fading and gives it no authority.
 */
public enum Authority {

    /** Derived by the factory, such as a topic view. */
    INFERENCE,

    /** What an agent observed or judged, such as a readiness verdict or a survey of a repository. */
    AGENT_OBSERVATION,

    /** A person's answer to a task's question: it settles that question and sets no policy. */
    HUMAN_ANSWER,

    /** Requirements a run accepted. */
    ACCEPTED_REQUIREMENT,

    /** A rule approved by a person who may set it. */
    APPROVED_POLICY;

    public boolean atLeast(Authority other) {
        return compareTo(Objects.requireNonNull(other, "other")) >= 0;
    }

    /**
     * The authority of a proposition stored without one, from the kind of its producer as
     * {@code Producer#toString()} renders it: a person's statement is an answer, an agent's an
     * observation, and anything else an inference.
     */
    public static Authority of(String producer) {
        String kind = producer.substring(0, Math.max(0, producer.indexOf(':')));
        return switch (kind) {
            case "human" -> HUMAN_ANSWER;
            case "agent" -> AGENT_OBSERVATION;
            default -> INFERENCE;
        };
    }
}
