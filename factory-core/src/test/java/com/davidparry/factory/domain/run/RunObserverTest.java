package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class RunObserverTest {

    private static final RunResult COMPLETED = new RunResult(
            new RunState(RunStatus.COMPLETED, null, null, List.of(), 0L, 0L, 0L, 1), 1);

    private final List<String> heard = new ArrayList<>();

    @Test
    void theFirstObserverWrapsTheRestAroundThePassAndTheStep() {
        RunObserver all = RunObserver.all(List.of(recording("outer"), recording("inner")));

        RunResult result = all.observeRun(new WorkId("REQ-1"), () -> {
            this.heard.add("pass");
            return COMPLETED;
        });
        StepOutcome<String> outcome = all.observeStep(AgentId.READINESS, () -> {
            this.heard.add("attempts");
            return new StepOutcome.Succeeded<>("ready", 1);
        });

        assertThat(result).isSameAs(COMPLETED);
        assertThat(outcome).isEqualTo(new StepOutcome.Succeeded<>("ready", 1));
        assertThat(this.heard).containsExactly(
                "outer pass REQ-1", "inner pass REQ-1", "pass", "inner pass ended", "outer pass ended",
                "outer step readiness", "inner step readiness", "attempts", "inner step ended", "outer step ended");
    }

    @Test
    void everyObserverHearsEveryEvent() {
        RunObserver all = RunObserver.all(List.of(recording("first"), recording("second")));

        all.stepAttempted(AgentId.READINESS, "transient");
        all.runStatusChanged(RunStatus.WAITING);
        all.clarificationRound();

        assertThat(this.heard).containsExactly("first readiness/transient", "second readiness/transient",
                "first waiting", "second waiting", "first round", "second round");
    }

    @Test
    void withoutObserversTheWorkStillRuns() {
        RunObserver none = RunObserver.all(List.of());

        assertThat(none.observeRun(new WorkId("REQ-1"), () -> COMPLETED)).isSameAs(COMPLETED);
        assertThat(none.observeStep(AgentId.READINESS, () -> new StepOutcome.Succeeded<>("ready", 1)).attempts())
                .isEqualTo(1);
        none.clarificationRound();
        RunObserver.none().clarificationRound();
        assertThat(this.heard).isEmpty();
    }

    private RunObserver recording(String name) {
        return new RunObserver() {
            @Override
            public RunResult observeRun(WorkId work, Supplier<RunResult> pass) {
                RunObserverTest.this.heard.add(name + " pass " + work.value());
                RunResult result = pass.get();
                RunObserverTest.this.heard.add(name + " pass ended");
                return result;
            }

            @Override
            public <O> StepOutcome<O> observeStep(AgentId agent, Supplier<StepOutcome<O>> attempts) {
                RunObserverTest.this.heard.add(name + " step " + agent.value());
                StepOutcome<O> outcome = attempts.get();
                RunObserverTest.this.heard.add(name + " step ended");
                return outcome;
            }

            @Override
            public void stepAttempted(AgentId agent, String outcome) {
                RunObserverTest.this.heard.add(name + " " + agent.value() + "/" + outcome);
            }

            @Override
            public void runStatusChanged(RunStatus status) {
                RunObserverTest.this.heard.add(name + " " + status.code());
            }

            @Override
            public void clarificationRound() {
                RunObserverTest.this.heard.add(name + " round");
            }
        };
    }
}
