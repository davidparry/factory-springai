package com.davidparry.factory.adapter.pass;

import java.time.Duration;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;

/**
 * What a run's steps report for the factory's own meters, beside the events Embabel publishes.
 */
public interface PassListener {

    /** The step tag of a guardrail that stopped a whole run rather than one step's try. */
    String RUN = "run";

    /** The screen read a pass's texts in {@code took}: {@code allowed}, or the reason it refused. */
    default void screened(String outcome, Duration took) {
    }

    /**
     * A try of {@code agent} ended: {@code succeeded}, or the kind of failure, with its reason code;
     * {@code reason} is empty for a try that succeeded.
     */
    default void attempted(AgentId agent, String result, String reason) {
    }

    /** A guardrail stopped a try of {@code step}, an agent id, or the whole run when {@code step} is {@link #RUN}. */
    default void guardrailViolated(String step, ReasonCode reason) {
    }

    /** A request for a person opened. */
    default void humanRequested(AgentId agent, String kind, String rule) {
    }

    /** A person decided a request after {@code waited}. */
    default void humanDecided(String kind, String outcome, Duration waited) {
    }

    /** {@code agent} called MCP tool {@code tool}: {@code traced}, {@code failed}, or {@code unverified} when refused. */
    default void mcpCalled(String agent, String tool, String outcome) {
    }

    static PassListener none() {
        return new PassListener() {
        };
    }
}
