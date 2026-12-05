package com.davidparry.factory.domain.agent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

class StepRunnerTest {

    private static final StepKey STEP = new StepKey("readiness#1");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-29T12:00:00Z"));

    private final List<Duration> pauses = new ArrayList<>();

    private final List<String> heard = new ArrayList<>();

    private final List<AttemptContext> seen = new ArrayList<>();

    private final StepRunner runner = new StepRunner(StepRunnerTest::classify, RetryPolicy.defaults(), this.clock,
            this.pauses::add);

    private final AttemptListener listener = new AttemptListener() {
        @Override
        public void succeeded(AttemptContext attempt) {
            StepRunnerTest.this.heard.add(attempt.number() + ":ok");
        }

        @Override
        public void failed(AttemptContext attempt, StepFailure failure) {
            StepRunnerTest.this.heard.add(attempt.number() + ":" + failure.kind());
        }
    };

    @Test
    void aStepThatWorksRunsOnce() {
        StepOutcome<String> outcome = run(failingThen(List.of()), StepHistory.empty());

        assertThat(outcome).isEqualTo(new StepOutcome.Succeeded<>("done", 1));
        assertThat(this.heard).containsExactly("1:ok");
        assertThat(this.seen.getFirst().retryNote()).isNull();
    }

    @Test
    void transientFailuresBackOffAndTheThirdInARowEscalates() {
        assertThat(run(failingThen(List.of(transientFailure(), transientFailure())), StepHistory.empty()))
                .isEqualTo(new StepOutcome.Succeeded<>("done", 3));
        assertThat(this.pauses).containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));

        this.pauses.clear();
        StepOutcome<String> outcome = run(
                failingThen(List.of(transientFailure(), transientFailure(), transientFailure())), StepHistory.empty());

        assertThat(outcome).isInstanceOf(StepOutcome.Escalated.class);
        assertThat(outcome.attempts()).isEqualTo(3);
        assertThat(this.pauses).hasSize(2);
    }

    @Test
    void aConflictReRunsAtOnceOnTheNewBoard() {
        StepOutcome<String> outcome = run(failingThen(List.of(conflict(), conflict())), StepHistory.empty());

        assertThat(outcome).isEqualTo(new StepOutcome.Succeeded<>("done", 3));
        assertThat(this.pauses).containsOnly(Duration.ZERO);
        assertThat(this.seen).extracting(AttemptContext::retryNote).containsOnlyNulls();
    }

    /**
     * A semantic failure is retried once with a one-line note on what went wrong, then fails, and
     * the {@link AttemptListener} hears both failures.
     */
    @Test
    void aSemanticFailureIsRetriedOnceWithANoteAndThenFails() {
        StepOutcome<String> outcome = run(failingThen(List.of(truncated(), truncated())), StepHistory.empty());

        assertThat(outcome).isEqualTo(new StepOutcome.Failed<>(truncatedFailure(), 2));
        assertThat(this.seen.get(1).retryNote()).contains("cut off at the output limit").doesNotContain("\n");
        assertThat(this.heard).containsExactly("1:semantic", "2:semantic");
    }

    @Test
    void fatalFailuresAreNotRetriedAndBudgetsTerminate() {
        StepOutcome<String> refused = run(failingThen(List.of(fatal("unauthorized"))), StepHistory.empty());
        StepOutcome<String> broke = run(failingThen(List.of(fatal("token-budget"))), StepHistory.empty());
        StepOutcome<String> spent = run(failingThen(List.of(fatal("cost-budget"))), StepHistory.empty());

        assertThat(refused).isInstanceOf(StepOutcome.Failed.class);
        assertThat(refused.attempts()).isEqualTo(1);
        assertThat(broke).isInstanceOf(StepOutcome.Terminated.class);
        assertThat(spent).as("a dollar limit stops the step too").isInstanceOf(StepOutcome.Terminated.class);
        assertThat(spent.attempts()).isEqualTo(1);
        assertThat(this.pauses).isEmpty();
    }

    @Test
    void theDeadlineBoundsRetriesEvenWhenEachAttemptIsSlow() {
        Function<AttemptContext, String> slow = attempt -> {
            this.seen.add(attempt);
            this.clock.advance(Duration.ofMinutes(3));
            throw transientFailure();
        };

        StepOutcome<String> outcome = this.runner.run(STEP, StepHistory.empty(), slow, this.listener);

        assertThat(outcome).isInstanceOf(StepOutcome.Terminated.class);
        assertThat(((StepOutcome.Terminated<String>) outcome).failure().reason()).isEqualTo("step-deadline");
        assertThat(outcome.attempts()).isEqualTo(2);
    }

    @Test
    void aPauseThatOverrunsTheDeadlineEndsTheStepBeforeItsNextAttempt() {
        StepRunner oversleeping = new StepRunner(StepRunnerTest::classify, RetryPolicy.defaults(), this.clock,
                pause -> this.clock.advance(Duration.ofMinutes(6)));

        StepOutcome<String> outcome = oversleeping.run(STEP, StepHistory.empty(),
                failingThen(List.of(transientFailure())), this.listener);

        assertThat(outcome).isInstanceOf(StepOutcome.Terminated.class);
        assertThat(((StepOutcome.Terminated<String>) outcome).failure().reason()).isEqualTo("step-deadline");
        assertThat(outcome.attempts()).isEqualTo(1);
    }

    @Test
    void aTryLimitPausesTheStepOnlyForTheFailuresItCounts() {
        StepOptions options = new StepOptions(
                List.of(new TryLimit(1, 3, Set.of("transient")), new TryLimit(2, 1, Set.of("semantic"))), null);

        StepOutcome<String> outcome = this.runner.run(STEP, StepHistory.empty(), failingThen(List.of(truncated())),
                this.listener, options);

        assertThat(outcome).isEqualTo(new StepOutcome.Paused<>(truncatedFailure(), 1, 2));
    }

    @Test
    void aFailureNoTryLimitCountsIsHeldToTheRetryPolicy() {
        StepOptions options = new StepOptions(List.of(new TryLimit(1, 1, Set.of("semantic"))), null);

        StepOutcome<String> outcome = this.runner.run(STEP, StepHistory.empty(),
                failingThen(List.of(transientFailure(), transientFailure(), transientFailure())), this.listener,
                options);

        assertThat(outcome).isInstanceOf(StepOutcome.Escalated.class);
        assertThat(outcome.attempts()).isEqualTo(3);
    }

    @Test
    void aResumedStepKeepsItsCountsAndItsNote() {
        StepHistory twoTransient = new StepHistory(2, 2, Map.of("transient", 2), transientFailure().failure(), null);
        StepHistory oneSemantic = new StepHistory(1, 1, Map.of("semantic", 1), truncatedFailure(), null);
        StepHistory fatal = new StepHistory(1, 1, Map.of("fatal", 1), new StepFailure.Fatal("unauthorized", ""),
                null);

        StepOutcome<String> escalated = run(failingThen(List.of(transientFailure())), twoTransient);
        assertThat(escalated).isInstanceOf(StepOutcome.Escalated.class);
        assertThat(escalated.attempts()).isEqualTo(3);

        this.seen.clear();
        assertThat(run(failingThen(List.of()), oneSemantic)).isEqualTo(new StepOutcome.Succeeded<>("done", 2));
        assertThat(this.seen.getFirst().number()).isEqualTo(2);
        assertThat(this.seen.getFirst().retryNote()).contains("cut off");

        this.seen.clear();
        assertThat(run(failingThen(List.of()), fatal)).isInstanceOf(StepOutcome.Failed.class);
        assertThat(this.seen).as("a step that already failed for good is not run again").isEmpty();
    }

    @Test
    void aRetryOffersTheSelectionThePreviousAttemptMade() {
        ContextSelection chosen = new ContextSelection(List.of("e4"), 0.8, "latest answer");
        Function<AttemptContext, String> attempts = attempt -> {
            this.seen.add(attempt);
            if (attempt.number() == 1) {
                attempt.report().context(chosen, "fp-1");
                throw transientFailure();
            }
            return "done";
        };

        this.runner.run(STEP, StepHistory.empty(), attempts, this.listener);

        assertThat(this.seen.get(1).priorSelection()).isEqualTo(chosen);
        assertThat(this.seen.get(1).priorFingerprint()).isEqualTo("fp-1");
    }

    @Test
    void anAttemptThatReturnsNothingIsASemanticFailure() {
        StepOutcome<String> outcome = this.runner.run(STEP, StepHistory.empty(), attempt -> null, this.listener);

        assertThat(outcome).isInstanceOf(StepOutcome.Failed.class);
        assertThat(((StepOutcome.Failed<String>) outcome).failure().reason()).isEqualTo("empty-output");
    }

    private StepOutcome<String> run(Function<AttemptContext, String> attempt, StepHistory history) {
        return this.runner.run(STEP, history, attempt, this.listener);
    }

    private Function<AttemptContext, String> failingThen(List<StepFailureException> failures) {
        List<StepFailureException> remaining = new ArrayList<>(failures);
        return attempt -> {
            this.seen.add(attempt);
            if (!remaining.isEmpty()) {
                throw remaining.removeFirst();
            }
            return "done";
        };
    }

    private static StepFailure classify(Throwable error) {
        return error instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName());
    }

    private static StepFailureException transientFailure() {
        return new StepFailureException(new StepFailure.Transient("rate-limited", "HTTP 429"));
    }

    private static StepFailureException conflict() {
        return new StepFailureException(new StepFailure.Conflict("board-moved", ""));
    }

    private static StepFailure truncatedFailure() {
        return new StepFailure.Semantic("output-truncated", "the reply hit max_tokens");
    }

    private static StepFailureException truncated() {
        return new StepFailureException(truncatedFailure());
    }

    private static StepFailureException fatal(String reason) {
        return new StepFailureException(new StepFailure.Fatal(reason, ""));
    }
}
