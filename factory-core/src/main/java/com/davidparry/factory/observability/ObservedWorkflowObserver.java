package com.davidparry.factory.observability;

import java.util.Objects;
import java.util.function.Supplier;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunResult;

/**
 * Observes each pass of a run, its steps and each call on a model with Micrometer, so they share
 * one trace. Spring AI observes the chat client, its advisors, the model and tools inside whatever
 * observation is current, so those nest under the call and the step that made them.
 *
 * <p>Each observation also times itself with its low-cardinality values as tags, so those are the
 * bounded codes {@link AppMeters} allows. The work id is high cardinality: it reaches spans, never
 * a meter.
 */
public class ObservedWorkflowObserver implements RunObserver, AgentObserver {

    private final ObservationRegistry registry;

    public ObservedWorkflowObserver(ObservationRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public RunResult observeRun(WorkId work, Supplier<RunResult> pass) {
        Observation observation = Observation.createNotStarted(AppMeters.RUN, this.registry)
                .contextualName("run")
                .lowCardinalityKeyValue("status", AppMeters.NONE)
                .highCardinalityKeyValue("work", work.value());
        return observation.observe(() -> {
            RunResult result = pass.get();
            observation.lowCardinalityKeyValue("status", result.state().status().code());
            return result;
        });
    }

    @Override
    public <O> StepOutcome<O> observeStep(AgentId agent, Supplier<StepOutcome<O>> attempts) {
        Observation observation = Observation.createNotStarted(AppMeters.STEP, this.registry)
                .contextualName("step " + agent.value())
                .lowCardinalityKeyValue("step", agent.value())
                .lowCardinalityKeyValue("outcome", AppMeters.NONE);
        return observation.observe(() -> {
            StepOutcome<O> outcome = attempts.get();
            observation.lowCardinalityKeyValue("outcome", outcome(outcome));
            return outcome;
        });
    }

    @Override
    public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
        AgentObserver.super.guardrailViolated(agent, model, rule);
    }

    @Override
    public <T> T observeCall(AgentId agent, String model, Supplier<T> call) {
        String name = model == null || model.isBlank() ? AppMeters.NONE : model;
        return Observation.createNotStarted(AppMeters.MODEL_CALL, this.registry)
                .contextualName("call " + name)
                .lowCardinalityKeyValue("step", agent.value())
                .lowCardinalityKeyValue("model", name)
                .observe(call);
    }

    private static String outcome(StepOutcome<?> outcome) {
        return switch (outcome) {
            case StepOutcome.Succeeded<?> succeeded -> "succeeded";
            case StepOutcome.Failed<?> failed -> "failed";
            case StepOutcome.Escalated<?> escalated -> "escalated";
            case StepOutcome.Terminated<?> terminated -> "terminated";
            case StepOutcome.Paused<?> paused -> "paused";
        };
    }
}
