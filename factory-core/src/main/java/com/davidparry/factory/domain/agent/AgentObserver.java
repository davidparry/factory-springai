package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

import com.davidparry.factory.domain.model.PromptUsage;

/**
 * Hears what happens inside agent calls, so metrics and traces stay out of the domain. Every value
 * it hears is an agent id, a model or tool name, a bounded code or a number; none is a work id or
 * prompt text.
 */
public interface AgentObserver {

    /**
     * One call of the agent on {@code model}, its schema repairs and tool rounds included;
     * {@code model} is {@code unprofiled} when the call has no profiled model. An observer can see
     * what the call does as part of it.
     */
    default <T> T observeCall(AgentId agent, String model, Supplier<T> call) {
        return call.get();
    }

    /**
     * A code-enforced rule refused a call on {@code model}, or its reply: {@code context-budget},
     * {@code schema}, ... {@code model} is {@code unprofiled} when the call has no profiled model,
     * and null for {@code mcp-unverified}, which the tool call reports without knowing the model.
     */
    default void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
    }

    /**
     * A code-enforced rule corrected the reply {@code model} gave and the corrected reply was kept,
     * such as {@code ready-without-citation} making a READY verdict NEEDS_CLARIFICATION.
     */
    default void outputCorrected(AgentId agent, String model, ReasonCode rule) {
    }

    /**
     * A code-enforced rule refused a call of the pack tool {@code tool} during a call on
     * {@code model}, and the model read why as the tool's result, such as {@code tool-max}.
     * {@code tool} is the pack's tool id.
     */
    default void toolRefused(AgentId agent, String model, String tool, ReasonCode rule) {
    }

    /**
     * {@code agent}'s output passed its guard, as the guard kept or corrected it, and the board took
     * it. {@code model} gave the answer.
     */
    default void outputVerified(AgentId agent, String model, Object output) {
    }

    /** The model's output failed the schema and was asked for again {@code repairs} times. */
    default void schemaRepaired(AgentId agent, int repairs) {
    }

    /**
     * The prompt was planned: {@code tokens} is its estimated size and {@code outcome} is
     * {@code fit}, {@code selected} or {@code fallback}. A refused prompt is a guardrail violation.
     */
    default void contextPlanned(AgentId agent, String model, int tokens, String outcome) {
    }

    /**
     * What one of the agent's models did with a call: {@code served}, {@code skipped-cooling},
     * {@code skipped-near-budget} when a model ahead of it answered first, {@code skipped-disabled},
     * {@code skipped-drifted} when it missed a golden case of the canary, {@code skipped-missing},
     * {@code skipped-budget}, {@code skipped-context-budget} when the task
     * does not fit that model's window, or {@code failed-<reason>}. Only a failure the next model
     * could avoid moves the call on.
     */
    default void modelRouted(AgentId agent, String model, String outcome) {
    }

    /** What a call on a model with prices cost in US dollars, whether it answered or not. */
    default void modelSpent(AgentId agent, String model, double usd) {
    }

    /** The tokens a call on {@code model} read and wrote, whether it answered or not. */
    default void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
    }

    /**
     * One MCP tool call on {@code tool}, with {@code outcome} {@code traced} when {@code _meta}
     * carried this agent, {@code unverified} when it did not, or {@code failed} when the call was
     * traced and the server then failed. A call the factory makes itself for {@code agent}'s step,
     * outside the model's tool loop, is {@code traced} when the server answered and {@code failed}
     * when it threw or reported an error. {@code tool} is the tool's name. Neither argument is a
     * work id or the call's arguments.
     */
    default void mcpCalled(AgentId agent, String tool, String outcome) {
    }

    /**
     * How long an MCP tool call that reached its server took, under the same step, tool and
     * outcome as its {@link #mcpCalled}. An {@code unverified} call never reaches the server.
     */
    default void mcpTimed(AgentId agent, String tool, String outcome, Duration took) {
    }

    /** An observer that ignores every event and runs each call as it is. */
    static AgentObserver none() {
        return NoOp.INSTANCE;
    }

    /** Every observer hears every event, and the first one's {@link #observeCall} wraps the rest. */
    static AgentObserver all(List<AgentObserver> observers) {
        List<AgentObserver> copy = List.copyOf(observers);
        return new AgentObserver() {
            @Override
            public <T> T observeCall(AgentId agent, String model, Supplier<T> call) {
                Supplier<T> wrapped = call;
                for (AgentObserver observer : copy.reversed()) {
                    Supplier<T> inner = wrapped;
                    wrapped = () -> observer.observeCall(agent, model, inner);
                }
                return wrapped.get();
            }

            @Override
            public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
                copy.forEach(observer -> observer.guardrailViolated(agent, model, rule));
            }

            @Override
            public void outputCorrected(AgentId agent, String model, ReasonCode rule) {
                copy.forEach(observer -> observer.outputCorrected(agent, model, rule));
            }

            @Override
            public void toolRefused(AgentId agent, String model, String tool, ReasonCode rule) {
                copy.forEach(observer -> observer.toolRefused(agent, model, tool, rule));
            }

            @Override
            public void outputVerified(AgentId agent, String model, Object output) {
                copy.forEach(observer -> observer.outputVerified(agent, model, output));
            }

            @Override
            public void schemaRepaired(AgentId agent, int repairs) {
                copy.forEach(observer -> observer.schemaRepaired(agent, repairs));
            }

            @Override
            public void contextPlanned(AgentId agent, String model, int tokens, String outcome) {
                copy.forEach(observer -> observer.contextPlanned(agent, model, tokens, outcome));
            }

            @Override
            public void modelRouted(AgentId agent, String model, String outcome) {
                copy.forEach(observer -> observer.modelRouted(agent, model, outcome));
            }

            @Override
            public void modelSpent(AgentId agent, String model, double usd) {
                copy.forEach(observer -> observer.modelSpent(agent, model, usd));
            }

            @Override
            public void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
                copy.forEach(observer -> observer.modelTokens(agent, model, prompt, completionTokens));
            }

            @Override
            public void mcpCalled(AgentId agent, String tool, String outcome) {
                copy.forEach(observer -> observer.mcpCalled(agent, tool, outcome));
            }

            @Override
            public void mcpTimed(AgentId agent, String tool, String outcome, Duration took) {
                copy.forEach(observer -> observer.mcpTimed(agent, tool, outcome, took));
            }
        };
    }

    /** The observer {@link AgentObserver#none()} returns. */
    final class NoOp implements AgentObserver {

        private static final NoOp INSTANCE = new NoOp();
    }
}
