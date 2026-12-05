# StepRunner

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepRunner.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepRunner.java).

## The type

Runs one step until it succeeds or its `RetryPolicy` says stop. Each failure is classified, reported to the `AttemptListener`, and then either retried or turned into the step's outcome. A resumed step passes its `StepHistory` so counts carry on where they stopped.

Public surface:

- `StepRunner(FailureClassifier classifier, RetryPolicy policy, Clock clock, Sleeper sleeper)`
- `<O> StepOutcome<O> run(StepKey step, StepHistory history, Function<AttemptContext, O> attempt, AttemptListener listener)`: Runs attempts at `step`, carrying on from `history`, until one returns a value or the policy stops the step.
- `<O> StepOutcome<O> run(StepKey step, StepHistory history, Function<AttemptContext, O> attempt, AttemptListener listener, StepOptions options)`: Runs attempts at `step` as `run(StepKey, StepHistory, Function, AttemptListener)` does, within the step's own try limits, with the options' note on its first attempt.

## Training

1. What is `StepRunner` responsible for?
2. Which methods does `StepRunner` expose?
3. What does the test `aSemanticFailureIsRetriedOnceWithANoteAndThenFails` cover?

### Answers

1. Runs one step until it succeeds or its `RetryPolicy` says stop.
2. `run`.
3. `aSemanticFailureIsRetriedOnceWithANoteAndThenFails` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepRunnerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepRunnerTest.java): A semantic failure is retried once with a one-line note on what went wrong, then fails, and the `AttemptListener` hears both failures. Other tests in that file: `aStepThatWorksRunsOnce`, `transientFailuresBackOffAndTheThirdInARowEscalates`, `aConflictReRunsAtOnceOnTheNewBoard`, `fatalFailuresAreNotRetriedAndBudgetsTerminate`, `theDeadlineBoundsRetriesEvenWhenEachAttemptIsSlow`, `aPauseThatOverrunsTheDeadlineEndsTheStepBeforeItsNextAttempt`, `aTryLimitPausesTheStepOnlyForTheFailuresItCounts`, `aFailureNoTryLimitCountsIsHeldToTheRetryPolicy`, `aResumedStepKeepsItsCountsAndItsNote`, `aRetryOffersTheSelectionThePreviousAttemptMade`, `anAttemptThatReturnsNothingIsASemanticFailure`.
