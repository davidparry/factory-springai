# StepAttempt

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepAttempt.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepAttempt.java).

## The type

One try at a step, kept on the run's blackboard: what came back, or why it failed. A failed try names its failure's kind, so a person's rules can count the failures they care about.

Public surface:

- `StepAttempt(String step, String agent, int number, Result result, String failureKind, String reason, String detail, String outputType, String output, String model)`
- `static StepAttempt succeeded(StepKey step, AgentId agent, int number, String outputType, String output, String model)`: A try that came back with `output`, of type `outputType`.
- `static StepAttempt failed(StepKey step, AgentId agent, int number, StepFailure failure, String model)`: A try that failed with `failure`.
- `boolean succeeded()`
- `StepFailure failure()`: The failure of a failed try; `null` for a success.
- `String toString()`: Leaves the output and the detail out: either can quote the requirements.

Nested enum `StepAttempt.Result`:

- `SUCCEEDED`
- `FAILED`

## Training

1. What is `StepAttempt` responsible for?
2. Which methods does `StepAttempt` expose?
3. What does the test `aSuccessKeepsItsOutputAndModelThroughJson` cover?

### Answers

1. One try at a step, kept on the run's blackboard: what came back, or why it failed.
2. `succeeded`, `failed`, `failure`, `toString`.
3. `aSuccessKeepsItsOutputAndModelThroughJson` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepAttemptTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepAttemptTest.java): A success keeps its output and model through the JSON a run's snapshot stores. Other tests in that file: `aFailureRebuildsItsClassAndItsTextStaysOutOfToString`, `anAttemptNeedsItsNumberAndWhatItsResultNeeds`.
