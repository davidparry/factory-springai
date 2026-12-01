# RunState

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunState.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunState.java).

## The type

One entry of the `run-status` slice; the newest wins. Times are epoch millis because board payloads stay free of java.time.

Public surface:

- `RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis, long updatedAtMillis, long tokensSpent, int stepsRun)`

## Training

1. What is `RunState` responsible for?
2. How is a `RunState` constructed?
3. What does the test `timesRunForwardAndCountsAreNeverNegative` cover?

### Answers

1. One entry of the `run-status` slice; the newest wins.
2. `RunState(RunStatus status, String reason, String step, List<String> contexts, long startedAtMillis, long updatedAtMillis, long tokensSpent, int stepsRun)`
3. `timesRunForwardAndCountsAreNeverNegative` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunStateTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunStateTest.java) is the first test of `RunState`. It exercises the behavior named by that method: times run forward and counts are never negative. Other tests in that file: `noContextsMeansNone`.
