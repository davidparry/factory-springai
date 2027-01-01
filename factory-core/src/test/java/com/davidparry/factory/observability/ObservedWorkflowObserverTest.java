package com.davidparry.factory.observability;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import io.micrometer.core.instrument.observation.DefaultMeterObservationHandler;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObservedWorkflowObserverTest {

    private static final WorkId WORK = new WorkId("REQ-7");

    private final List<Observation.Context> stopped = new CopyOnWriteArrayList<>();

    private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

    private final ObservationRegistry registry = ObservationRegistry.create();

    private final ObservedWorkflowObserver observer = new ObservedWorkflowObserver(this.registry);

    ObservedWorkflowObserverTest() {
        this.meters.config().meterFilter(MetricTagGuard.denyHighCardinality());
        this.registry.observationConfig()
                .observationHandler(new Recorder(this.stopped))
                .observationHandler(new DefaultMeterObservationHandler(this.meters));
    }

    @Test
    void springAisChatClientObservationNestsUnderTheCallTheStepAndTheRun() {
        ChatClient client = ChatClient.create(ScriptedChatModel.scripted().respondsWith("ready"), this.registry);

        this.observer.observeRun(WORK, () -> {
            this.observer.observeStep(AgentId.READINESS, () -> new StepOutcome.Succeeded<>(
                    this.observer.observeCall(AgentId.READINESS, "probe-model",
                            () -> client.prompt().user("ready?").call().content()), 1));
            return completed();
        });

        Observation.Context run = stopped(AppMeters.RUN);
        Observation.Context step = stopped(AppMeters.STEP);
        Observation.Context call = stopped(AppMeters.MODEL_CALL);
        assertThat(parent(stopped("spring.ai.chat.client"))).isSameAs(call);
        assertThat(parent(call)).isSameAs(step);
        assertThat(parent(step)).isSameAs(run);
        assertThat(run.getParentObservation()).isNull();
    }

    @Test
    void eachObservationCarriesItsCodesAndOnlyTheSpanGetsTheWorkId() {
        this.observer.observeRun(WORK, () -> {
            this.observer.observeStep(AgentId.READINESS, () -> new StepOutcome.Escalated<>(
                    new StepFailure.Semantic(ReasonCode.UNPARSEABLE, "the reply did not parse"), 3));
            this.observer.observeCall(AgentId.READINESS, null, () -> "text");
            return completed();
        });

        Observation.Context run = stopped(AppMeters.RUN);
        assertThat(run.getLowCardinalityKeyValue("status").getValue()).isEqualTo("completed");
        assertThat(run.getHighCardinalityKeyValue("work").getValue()).isEqualTo("REQ-7");
        assertThat(stopped(AppMeters.STEP).getLowCardinalityKeyValue("outcome").getValue()).isEqualTo("escalated");
        assertThat(stopped(AppMeters.MODEL_CALL).getLowCardinalityKeyValue("model").getValue())
                .as("a call without a profiled model").isEqualTo(AppMeters.NONE);

        assertThat(this.meters.get(AppMeters.RUN).tags("status", "completed", "error", "none").timer().count())
                .isEqualTo(1);
        assertThat(this.meters.get(AppMeters.STEP).tags("step", "readiness", "outcome", "escalated").timer().count())
                .isEqualTo(1);
        assertThat(this.meters.get(AppMeters.MODEL_CALL).tags("step", "readiness", "model", "none").timer().count())
                .isEqualTo(1);
        assertThat(this.meters.getMeters()).allSatisfy(meter -> {
            assertThat(MetricTagGuard.disallowedTagKeys(meter.getId().getName(), meter.getId().getTags())).isEmpty();
            assertThat(meter.getId().getTags()).noneMatch(tag -> tag.getValue().equals(WORK.value()));
        });
    }

    @Test
    void aTerminatedStepAndACallWithABlankModelAreNamedToo() {
        this.observer.observeStep(AgentId.READINESS,
                () -> new StepOutcome.Terminated<>(new StepFailure.Fatal("step-deadline", "the deadline passed"), 2));
        this.observer.observeStep(AgentId.READINESS, () -> new StepOutcome.Failed<>(
                new StepFailure.Fatal("step-deadline", "failed"), 2));
        this.observer.observeStep(AgentId.READINESS, () -> new StepOutcome.Paused<>(
                new StepFailure.Fatal("tries", "paused"), 1, 1));
        this.observer.guardrailViolated(AgentId.READINESS, "probe-model", ReasonCode.SCHEMA_INVALID);
        this.observer.observeCall(AgentId.READINESS, " ", () -> "text");

        assertThat(stopped(AppMeters.STEP).getLowCardinalityKeyValue("outcome").getValue()).isEqualTo("terminated");
        assertThat(stopped(AppMeters.MODEL_CALL).getLowCardinalityKeyValue("model").getValue())
                .isEqualTo(AppMeters.NONE);
    }

    @Test
    void aStepThatThrowsStopsWithItsError() {
        IllegalStateException boom = new IllegalStateException("the board moved");

        assertThatThrownBy(() -> this.observer.observeStep(AgentId.READINESS, () -> {
            throw boom;
        })).isSameAs(boom);

        Observation.Context step = stopped(AppMeters.STEP);
        assertThat(step.getError()).isSameAs(boom);
        assertThat(step.getLowCardinalityKeyValue("outcome").getValue()).isEqualTo(AppMeters.NONE);
        assertThat(this.meters.get(AppMeters.STEP).tag("error", "IllegalStateException").timer().count()).isEqualTo(1);
    }

    @Test
    void withoutARegistryTheWorkStillRuns() {
        ObservedWorkflowObserver unobserved = new ObservedWorkflowObserver(ObservationRegistry.NOOP);

        assertThat(unobserved.observeRun(WORK, ObservedWorkflowObserverTest::completed).status())
                .isEqualTo(RunStatus.COMPLETED);
        assertThat(unobserved.observeCall(AgentId.READINESS, "probe-model", () -> "text")).isEqualTo("text");
    }

    private Observation.Context stopped(String name) {
        return this.stopped.stream()
                .filter(context -> name.equals(context.getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No " + name + " observation stopped among "
                        + this.stopped.stream().map(Observation.Context::getName).toList()));
    }

    private static Object parent(Observation.Context context) {
        return context.getParentObservation() == null ? null : context.getParentObservation().getContextView();
    }

    private static RunResult completed() {
        return new RunResult(new RunState(RunStatus.COMPLETED, null, null, List.of(), 0L, 0L, 0L, 1), 1);
    }

    private record Recorder(List<Observation.Context> stopped) implements ObservationHandler<Observation.Context> {

        @Override
        public void onStop(Observation.Context context) {
            this.stopped.add(context);
        }

        @Override
        public boolean supportsContext(Observation.Context context) {
            return true;
        }
    }
}
