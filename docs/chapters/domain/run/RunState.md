# RunState

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunState.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunState.java).

## The type

One entry of the `run-status` slice; the newest wins. Times are epoch millis because board payloads stay free of java.time.

Public surface:

- `RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis, long updatedAtMillis, long tokensSpent, int stepsRun, List<String> publishTo)`
- `String AWAITING_ANSWERS = "awaiting-answers"`: The reason of a run waiting for answers to its readiness verdict's questions.
- `RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis, long updatedAtMillis, long tokensSpent, int stepsRun)`: A state whose run asked to publish nowhere in particular.
- `boolean awaitingAnswers()`: Whether the run waits for answers to its readiness verdict's questions.

## Training

1. What is `RunState` responsible for?
2. Which methods does `RunState` expose?
3. What does the test `timesRunForwardAndCountsAreNeverNegative` cover?

### Answers

1. One entry of the `run-status` slice; the newest wins.
2. `awaitingAnswers`.
3. `timesRunForwardAndCountsAreNeverNegative` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunStateTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunStateTest.java) is the first test of `RunState`. It exercises the behavior named by that method: times run forward and counts are never negative. Other tests in that file: `noContextsMeansNone`, `aStateKeepsTheContextsItsRunAskedToPublishTo`, `onlyARunWaitingForItsVerdictsAnswersAwaitsAnswers`.
