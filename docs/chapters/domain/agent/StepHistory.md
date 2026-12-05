# StepHistory

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepHistory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepHistory.java).

## The type

What earlier attempts at a step left behind, so a resumed step keeps its counts instead of starting its retries over.

Public surface:

- `StepHistory(int attempts, int consecutiveFailures, Map<String, Integer> retriesUsed, StepFailure lastFailure, AttemptReport lastReport)`
- `static StepHistory empty()`
- `static StepHistory of(List<StepAttempt> attempts)`: Counts from a step's stored attempts, oldest first.
- `static StepHistory since(List<StepAttempt> attempts, int earlier)`: Counts from the attempts made since a person sent the step back, oldest first, numbering on after the `earlier` attempts made before: the step starts its counts over.

## Training

1. What is `StepHistory` responsible for?
2. Which methods does `StepHistory` expose?
3. What does the test `failuresCannotOutnumberAttempts` cover?

### Answers

1. What earlier attempts at a step left behind, so a resumed step keeps its counts instead of starting its retries over.
2. `empty`, `of`, `since`.
3. `failuresCannotOutnumberAttempts` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepHistoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepHistoryTest.java) is the first test of `StepHistory`. It exercises the behavior named by that method: failures cannot outnumber attempts. Other tests in that file: `attemptsBeforeASendBackCannotBeNegative`, `aSuccessClearsTheFailuresBeforeIt`.
