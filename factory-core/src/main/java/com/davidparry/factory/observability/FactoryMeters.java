package com.davidparry.factory.observability;

import java.time.Duration;
import java.util.Objects;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import com.embabel.agent.api.event.AbstractAgentProcessEvent;
import com.embabel.agent.api.event.AgentProcessCompletedEvent;
import com.embabel.agent.api.event.AgentProcessEvent;
import com.embabel.agent.api.event.AgentProcessFailedEvent;
import com.embabel.agent.api.event.AgentProcessTerminatedEvent;
import com.embabel.agent.api.event.AgentProcessWaitingEvent;
import com.embabel.agent.api.event.AgenticEventListener;
import com.embabel.agent.api.event.ObjectAddedEvent;
import com.embabel.agent.core.EarlyTermination;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.PassListener;
import com.davidparry.factory.adapter.pass.RunStates;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;

/**
 * The factory's own meters, from what its steps report and from the events Embabel publishes for
 * each run: the screen, tries and guardrails, people's requests and decisions, objects added to a
 * run's blackboard, and the status a run enters. Model calls, their tokens and cost, and tool calls
 * are Embabel's meters ({@code embabel.llm.*}, {@code embabel.tool.*}). The step tag is an agent id,
 * which comes from the packs and so stays bounded, or {@code run}.
 */
public final class FactoryMeters implements PassListener, AgenticEventListener {

    static final String APPENDED = "appended";

    private final MeterRegistry registry;

    private final RunStates states;

    public FactoryMeters(MeterRegistry registry, RunStates states) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.states = Objects.requireNonNull(states, "states");
    }

    @Override
    public void screened(String outcome, Duration took) {
        Timer.builder(AppMeters.SCREEN).tag("outcome", outcome).register(this.registry).record(took);
    }

    @Override
    public void attempted(AgentId agent, String result, String reason) {
        this.registry.counter(AppMeters.STEP_ATTEMPT, "step", agent.value(), "outcome", result).increment();
        if (ReasonCode.SCHEMA_INVALID.code().equals(reason) || ReasonCode.UNPARSEABLE.code().equals(reason)) {
            this.registry.counter(AppMeters.SCHEMA_RETRY, "step", agent.value()).increment();
        }
    }

    @Override
    public void guardrailViolated(String step, ReasonCode reason) {
        this.registry.counter(AppMeters.GUARDRAIL_VIOLATION,
                AppMeters.guardrailTags(reason.code(), step, AppMeters.NONE, AppMeters.REFUSED)).increment();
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

    @Override
    public void mcpCalled(String agent, String tool, String outcome) {
        this.registry.counter(AppMeters.MCP_CALL, "step", agent, "tool", tool, "outcome", outcome).increment();
    }

    @Override
    public void onProcessEvent(AgentProcessEvent event) {
        if (!(event instanceof AbstractAgentProcessEvent process)
                || !FactoryPass.NAME.equals(process.getAgentProcess().getAgent().getName())) {
            return;
        }
        switch (event) {
            case ObjectAddedEvent added -> this.registry.counter(AppMeters.MEMORY_WRITE, "step",
                    added.getValue() instanceof StepAttempt attempt ? attempt.agent() : PassListener.RUN,
                    "outcome", APPENDED).increment();
            case EarlyTermination stopped -> guardrailViolated(PassListener.RUN,
                    ReasonCode.of(RunStates.stopReason(stopped)).orElse(ReasonCode.BUDGET));
            case AgentProcessWaitingEvent waiting -> status(waiting);
            case AgentProcessCompletedEvent completed -> status(completed);
            case AgentProcessFailedEvent failed -> status(failed);
            case AgentProcessTerminatedEvent terminated -> status(terminated);
            default -> {
            }
        }
    }

    private void status(AbstractAgentProcessEvent event) {
        this.registry.counter(AppMeters.RUN_STATUS, "status", this.states.of(event.getAgentProcess()).status().code())
                .increment();
    }
}
