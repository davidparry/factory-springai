package com.davidparry.factory.domain.agent;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * How one agent's reply is handled, declared with its binding.
 *
 * @param factoryRecords whether the factory records the reply itself, once it has checked the
 *        evidence, so the agent writes nothing to the board
 * @param evidenceCheck a check of the reply against the input, run inside the model call so a
 *        refusal counts against that model
 * @param computed computes the reply in code, in place of a model; null for an agent a model answers
 */
public record AgentOptions<I, O>(boolean factoryRecords, BiConsumer<I, O> evidenceCheck, Function<I, O> computed) {

    private static final AgentOptions<?, ?> DEFAULTS = new AgentOptions<>(false, null, null);

    @SuppressWarnings("unchecked")
    public static <I, O> AgentOptions<I, O> defaults() {
        return (AgentOptions<I, O>) DEFAULTS;
    }

    /** The factory records the reply. */
    public static <I, O> AgentOptions<I, O> recordedByFactory() {
        return new AgentOptions<>(true, null, null);
    }

    /** The factory records the reply, which is checked against its input inside the model call. */
    public static <I, O> AgentOptions<I, O> checked(BiConsumer<I, O> evidenceCheck) {
        return new AgentOptions<>(true, Objects.requireNonNull(evidenceCheck, "evidenceCheck"), null);
    }

    /** Code computes the reply. */
    public static <I, O> AgentOptions<I, O> computedBy(Function<I, O> computed) {
        return new AgentOptions<>(false, null, Objects.requireNonNull(computed, "computed"));
    }
}
