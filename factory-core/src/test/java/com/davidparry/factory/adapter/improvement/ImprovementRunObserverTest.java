package com.davidparry.factory.adapter.improvement;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

/** A pass is pending when it stops or throws, and dropped when it recorded nothing. */
class ImprovementRunObserverTest {

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    @AfterEach
    void reset() {
        Replay.close();
        Replay.use(ImprovementStore.none());
    }

    @Test
    void aStoreThatKeepsNothingRunsThePassUnrecorded() {
        RunResult result = new ImprovementRunObserver(ImprovementStore.none(), new ImprovementSignal(), null)
                .observeRun(new WorkId("billing"), () -> result(RunStatus.COMPLETED));

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
    }

    @Test
    void aPassThatRecordedNothingIsDropped() {
        Replay.use(this.store);

        new ImprovementRunObserver(this.store, new ImprovementSignal(), null)
                .observeRun(new WorkId("billing"), () -> result(RunStatus.COMPLETED));

        assertThat(this.store.list()).isEmpty();
    }

    @Test
    void aPassThatThrowsIsPendingAsFailedAndTheCallerSeesTheFailure() {
        Replay.use(this.store);
        IllegalStateException failure = new IllegalStateException("provider down");
        ImprovementRunObserver observer = new ImprovementRunObserver(this.store, new ImprovementSignal(), null);

        assertThatThrownBy(() -> observer.observeRun(new WorkId("billing"), () -> {
            Replay.nest("readiness");
            Replay.model("decision", "the requirements", "failed: provider down");
            Replay.unnest(true);
            throw failure;
        })).isSameAs(failure);
        assertThat(this.store.list()).singleElement().satisfies(pass -> {
            assertThat(pass.state()).isEqualTo("PENDING");
            assertThat(pass.status()).isEqualTo(RunStatus.FAILED);
            assertThat(pass.metrics()).isEqualTo("IllegalStateException");
        });
    }

    @Test
    void theMetricsNameTheStatusAndOnlyTheModelMeters() {
        Replay.use(this.store);
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        meters.counter("app.ai.calls").increment();
        meters.counter("jvm.gc.pause").increment();

        new ImprovementRunObserver(this.store, new ImprovementSignal(), meters).observeRun(new WorkId("billing"), () -> {
            Replay.nest("readiness");
            Replay.model("decision", "the requirements", "ready");
            Replay.unnest(true);
            return result(RunStatus.COMPLETED);
        });

        assertThat(this.store.list()).singleElement().satisfies(pass -> assertThat(pass.metrics())
                .startsWith("status: " + RunStatus.COMPLETED.code() + "\n")
                .contains("app.ai.calls")
                .doesNotContain("jvm.gc.pause"));
    }

    @Test
    void theTerminalStepIsRecordedAlongsideTheUnchangedModelTurn() {
        Replay.use(this.store);

        new ImprovementRunObserver(this.store, new ImprovementSignal(), null).observeRun(new WorkId("billing"), () -> {
            Replay.nest("development.validate");
            Replay.model("decision", "the whole prompt", "the whole reply");
            Replay.unnest(true);
            return new RunResult(new RunState(RunStatus.FAILED, "schema-invalid", "development.validate",
                    List.of(), 0L, 0L, 0L, 1), 1);
        });

        var pass = this.store.list().getFirst();
        assertThat(pass.metrics()).contains("step: development.validate\n");
        assertThat(this.store.turns(pass.id())).filteredOn(turn -> turn.kind() == TurnKind.MODEL).singleElement()
                .satisfies(turn -> assertThat(turn.payload()).isEqualTo("prompt:\nthe whole prompt\nreply:\nthe whole reply"));
    }

    @Test
    void aPassTheStoreCannotFinishStillReturnsTheRun() {
        InMemoryImprovementStore failing = spy(this.store);
        doThrow(new IllegalStateException("database down")).when(failing).finish(any(), any(), any());
        Replay.use(failing);

        RunResult result = new ImprovementRunObserver(failing, new ImprovementSignal(), null)
                .observeRun(new WorkId("billing"), () -> {
                    Replay.nest("readiness");
                    Replay.model("decision", "the requirements", "ready");
                    Replay.unnest(true);
                    return result(RunStatus.COMPLETED);
                });

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.store.list()).singleElement().satisfies(pass -> assertThat(pass.state()).isEqualTo("OPEN"));
    }

    private static RunResult result(RunStatus status) {
        return new RunResult(new RunState(status, null, null, List.of(), 0L, 0L, 0L, 1), 1);
    }
}
