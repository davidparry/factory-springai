package com.davidparry.factory.observability;

import java.time.Duration;
import java.util.Objects;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Turns agent and run events into meters. The step tag is the agent id, which comes from the pack
 * catalog and so stays bounded, or {@code run} for a guardrail that stopped the run; a run's step
 * key, which carries the round, is never a tag.
 */
public class MeteredWorkflowObserver implements AgentObserver, RunObserver {

    private final MeterRegistry registry;

    public MeteredWorkflowObserver(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
        this.registry.counter(AppMeters.GUARDRAIL_VIOLATION,
                AppMeters.guardrailTags(rule.code(), agent.value(), model, AppMeters.REFUSED)).increment();
    }

    @Override
    public void outputCorrected(AgentId agent, String model, ReasonCode rule) {
        this.registry.counter(AppMeters.GUARDRAIL_VIOLATION,
                AppMeters.guardrailTags(rule.code(), agent.value(), model, AppMeters.CORRECTED)).increment();
    }

    @Override
    public void toolRefused(AgentId agent, String model, String tool, ReasonCode rule) {
        this.registry.counter(AppMeters.GUARDRAIL_VIOLATION,
                AppMeters.guardrailTags(rule.code(), agent.value(), model, tool, AppMeters.REFUSED)).increment();
    }

    /** A readiness verdict is counted by its status; any other output is not a verdict. */
    @Override
    public void outputVerified(AgentId agent, String model, Object output) {
        if (output instanceof ReadinessVerdict verdict) {
            this.registry.counter(AppMeters.VERDICT, "status",
                    verdict.status() == null ? AppMeters.NONE : verdict.status().name()).increment();
        }
    }

    @Override
    public void schemaRepaired(AgentId agent, int repairs) {
        if (repairs > 0) {
            this.registry.counter(AppMeters.SCHEMA_RETRY, "step", agent.value()).increment(repairs);
        }
    }

    @Override
    public void contextPlanned(AgentId agent, String model, int tokens, String outcome) {
        DistributionSummary.builder(AppMeters.CONTEXT_TOKENS)
                .baseUnit("tokens")
                .tag("step", agent.value())
                .tag("model", model)
                .tag("outcome", outcome)
                .register(this.registry)
                .record(tokens);
    }

    @Override
    public void modelRouted(AgentId agent, String model, String outcome) {
        this.registry.counter(AppMeters.MODEL_ROUTE, "step", agent.value(), "model", model, "outcome", outcome)
                .increment();
    }

    @Override
    public void mcpCalled(AgentId agent, String tool, String outcome) {
        this.registry.counter(AppMeters.MCP_CALL, "step", agent.value(), "tool", tool, "outcome", outcome).increment();
    }

    @Override
    public void mcpTimed(AgentId agent, String tool, String outcome, Duration took) {
        Timer.builder(AppMeters.MCP_CALL_DURATION).tags("step", agent.value(), "tool", tool, "outcome", outcome)
                .register(this.registry).record(took);
    }

    @Override
    public void modelSpent(AgentId agent, String model, double usd) {
        Counter.builder(AppMeters.MODEL_COST)
                .baseUnit("usd")
                .tag("step", agent.value())
                .tag("model", model)
                .register(this.registry)
                .increment(usd);
    }

    @Override
    public void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens) {
        tokens(agent, model, "input", prompt.uncached());
        tokens(agent, model, "cache_read", prompt.cacheRead());
        tokens(agent, model, "cache_write", prompt.cacheWrite() + prompt.cacheWriteLong());
        tokens(agent, model, "output", completionTokens);
    }

    private void tokens(AgentId agent, String model, String type, long count) {
        Counter.builder(AppMeters.MODEL_TOKENS)
                .baseUnit("tokens")
                .tag("step", agent.value())
                .tag("model", model)
                .tag("type", type)
                .register(this.registry)
                .increment(count);
    }

    @Override
    public void stepAttempted(AgentId agent, String outcome) {
        this.registry.counter(AppMeters.STEP_ATTEMPT, "step", agent.value(), "outcome", outcome).increment();
    }

    @Override
    public void runStatusChanged(RunStatus status) {
        this.registry.counter(AppMeters.RUN_STATUS, "status", status.code()).increment();
    }

    @Override
    public void guardrailViolated(ReasonCode rule) {
        this.registry.counter(AppMeters.GUARDRAIL_VIOLATION,
                AppMeters.guardrailTags(rule.code(), "run", AppMeters.NONE, AppMeters.REFUSED)).increment();
    }

    @Override
    public void clarificationRound() {
        this.registry.counter(AppMeters.CLARIFICATION_ROUND).increment();
    }

    @Override
    public void screened(String outcome, Duration took) {
        Timer.builder(AppMeters.SCREEN).tag("outcome", outcome).register(this.registry).record(took);
    }

    @Override
    public void humanRequested(AgentId agent, String kind, String rule) {
        this.registry.counter(AppMeters.HUMAN_REQUEST, "step", agent.value(), "type", kind, "rule", rule).increment();
    }

    @Override
    public void humanDecided(String kind, String outcome, Duration waited) {
        this.registry.counter(AppMeters.HUMAN_DECISION, "type", kind, "outcome", outcome).increment();
        Timer.builder(AppMeters.HUMAN_WAIT).tag("type", kind).tag("outcome", outcome).register(this.registry)
                .record(waited);
    }
}
