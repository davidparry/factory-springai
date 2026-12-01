package com.davidparry.factory.domain.agent;

import java.util.Objects;
import java.util.function.Function;

/**
 * The Java half of an agent: typed I/O, how to turn input into task text, and the output guard.
 *
 * <p>Policy (model role, tools, skills, memories, prompt) lives in the agent's pack under
 * {@code agents/}. A binding holds what markdown cannot express safely.
 */
public record AgentBinding<I, O>(AgentId id, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage,
        OutputGuard<O> guard) {

    public AgentBinding {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(inputType, "inputType");
        Objects.requireNonNull(outputType, "outputType");
        Objects.requireNonNull(userMessage, "userMessage");
        Objects.requireNonNull(guard, "guard");
    }

    public static <I, O> AgentBinding<I, O> of(AgentId id, Class<I> inputType, Class<O> outputType,
            Function<I, String> userMessage, OutputGuard<O> guard) {
        return new AgentBinding<>(id, inputType, outputType, userMessage, guard);
    }

    /** A binding whose guard keeps every output unchanged. */
    public static <I, O> AgentBinding<I, O> of(AgentId id, Class<I> inputType, Class<O> outputType,
            Function<I, String> userMessage) {
        return of(id, inputType, outputType, userMessage, OutputGuard.none());
    }
}
