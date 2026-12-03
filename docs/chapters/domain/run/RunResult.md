# RunResult

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunResult.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunResult.java).

## The type

Where a run stopped this time: finished, or waiting for answers.

Public surface:

- `RunResult(RunState state, int stepsRun)`
- `RunStatus status()`
- `String reason()`

## Training

1. What is `RunResult` responsible for?
2. Which methods does `RunResult` expose?
3. What does the test `aResultReadsItsStatusAndReasonFromTheRunsState` cover?

### Answers

1. Where a run stopped this time: finished, or waiting for answers.
2. `status`, `reason`.
3. `aResultReadsItsStatusAndReasonFromTheRunsState` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunResultTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunResultTest.java) is the first test of `RunResult`. It exercises the behavior named by that method: a result reads its status and reason from the runs state. Other tests in that file: `aResultNeedsAState`.
