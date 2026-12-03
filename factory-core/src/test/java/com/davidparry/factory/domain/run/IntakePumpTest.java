package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IntakePumpTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryRunIntake intake = new InMemoryRunIntake();

    private final RecordingRuns runs = new RecordingRuns();

    private final IntakePump pump = new IntakePump(this.intake, this.runs, "Ada Lovelace");

    @Test
    void aStartRunsTheRequirementsOnItsContextsForTheDeploymentOwnerAtLowRisk() {
        RunResult result = this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START,
                "Charge the card. AC-1: the charge is in EUR.", List.of("billing")));

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.runs.started).singleElement().satisfies(start -> {
            assertThat(start.request()).isEqualTo(new RunRequest(WORK, List.of(new ContextId("billing")),
                    "Ada Lovelace", RiskTier.LOW));
            assertThat(start.requirements()).isEqualTo("Charge the card. AC-1: the charge is in EUR.");
        });
    }

    @Test
    void aStartKeepsTheOwnerAndTierItNames() {
        this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.", List.of(), "Grace",
                RiskTier.HIGH));

        assertThat(this.runs.started).singleElement().satisfies(start -> {
            assertThat(start.request().owner()).isEqualTo("Grace");
            assertThat(start.request().riskTier()).isEqualTo(RiskTier.HIGH);
        });
    }

    @Test
    void anAnswerGoesToTheRunsWaitingQuestions() {
        this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.ANSWER, "EUR is required.", List.of()));

        assertThat(this.runs.answers).containsExactly(WORK.value() + ": EUR is required.");
        assertThat(this.runs.started).isEmpty();
    }

    @Test
    void aStartWithNoOwnerAndNoDeploymentOwnerIsRefused() {
        IntakePump unowned = new IntakePump(this.intake, this.runs);

        assertThatThrownBy(() -> unowned.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.",
                List.of()))).isInstanceOf(UnownedStart.class);
        assertThat(this.runs.started).isEmpty();
    }

    @Test
    void drainHandlesEachWaitingMessageOnce() {
        this.intake.send(new IntakeMessage(WORK, IntakeMessage.Kind.START, "First.", List.of()));
        this.intake.send(new IntakeMessage(new WorkId("REQ-2"), IntakeMessage.Kind.ANSWER, "Second.", List.of()));

        assertThat(this.pump.drain(10)).isEqualTo(2);
        assertThat(this.pump.drain(10)).isZero();
        assertThat(this.runs.started).extracting(start -> start.request().work().value()).containsExactly("REQ-1");
        assertThat(this.runs.answers).containsExactly("REQ-2: Second.");
    }

    private record Start(RunRequest request, String requirements) {
    }

    private static final class RecordingRuns implements Runs {

        private final List<Start> started = new ArrayList<>();

        private final List<String> answers = new ArrayList<>();

        @Override
        public RunResult start(RunRequest request, String requirements) {
            this.started.add(new Start(request, requirements));
            return completed();
        }

        @Override
        public RunResult answer(WorkId work, String text) {
            this.answers.add(work.value() + ": " + text);
            return completed();
        }

        @Override
        public RunResult resume(WorkId work) {
            return completed();
        }

        @Override
        public Optional<RunState> state(WorkId work) {
            return Optional.empty();
        }

        @Override
        public Optional<RunGovernance> governance(WorkId work) {
            return Optional.empty();
        }

        @Override
        public Optional<List<Object>> board(WorkId work) {
            return Optional.empty();
        }

        private static RunResult completed() {
            return new RunResult(new RunState(RunStatus.COMPLETED, null, null, List.of(), 0L, 0L, 0L, 0), 0);
        }
    }
}
