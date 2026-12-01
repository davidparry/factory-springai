# AttemptListener

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AttemptListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AttemptListener.java).

## The type

Hears every attempt's end, so failed attempts can be recorded durably and counted. A successful attempt's record is written by the agent itself, in the same append as its output.

Public surface:

- `default void succeeded(AttemptContext attempt)`: Called when an attempt returns a value, just before the step succeeds.
- `default void failed(AttemptContext attempt, StepFailure failure)`: Called after each failed attempt with its failure, before the step retries or stops.
- `static AttemptListener none()`: A listener that ignores every attempt.

## Training

1. What is `AttemptListener` responsible for?
2. Which methods does `AttemptListener` expose?
3. What does the test `aSemanticFailureIsRetriedOnceWithANoteAndThenFails` cover?

### Answers

1. Hears every attempt's end, so failed attempts can be recorded durably and counted.
2. `succeeded`, `failed`, `none`.
3. `aSemanticFailureIsRetriedOnceWithANoteAndThenFails` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepRunnerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepRunnerTest.java): A semantic failure is retried once with a one-line note on what went wrong, then fails, and the `AttemptListener` hears both failures.
