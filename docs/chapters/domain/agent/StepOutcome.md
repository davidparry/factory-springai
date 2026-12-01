# StepOutcome

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepOutcome.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepOutcome.java).

## The type

How a step ended once its attempts were over: it succeeded, failed, escalated to a person, reached a try limit of its own, or was stopped by a budget or deadline.

Public surface:

- `int attempts()`: Attempts made, including those before a restart.

Nested record `StepOutcome.Succeeded`: The step produced `value`.

- `Succeeded(O value, int attempts)`

Nested record `StepOutcome.Failed`: A fatal failure that is not a budget or deadline, or a class of failure whose retries ran out.

- `Failed(StepFailure failure, int attempts)`

Nested record `StepOutcome.Escalated`: Too many failures in a row: the run cannot get further without a person.

- `Escalated(StepFailure failure, int attempts)`

Nested record `StepOutcome.Terminated`: A budget or deadline stopped the step.

- `Terminated(StepFailure failure, int attempts)`

Nested record `StepOutcome.Paused`: The step reached the try limit of its pack's `tries` rule at position `rule`: a person decides what happens next.

- `Paused(StepFailure failure, int attempts, int rule)`

Implemented by [StepOutcome.Escalated](StepOutcome.md), [StepOutcome.Failed](StepOutcome.md), [StepOutcome.Paused](StepOutcome.md), [StepOutcome.Succeeded](StepOutcome.md) and [StepOutcome.Terminated](StepOutcome.md).

## Training

1. What is `StepOutcome` responsible for?
2. Which methods does `StepOutcome` expose?
3. Which classes implement `StepOutcome`?

### Answers

1. How a step ended once its attempts were over: it succeeded, failed, escalated to a person, reached a try limit of its own, or was stopped by a budget or deadline.
2. `attempts`.
3. `StepOutcome.Escalated`, `StepOutcome.Failed`, `StepOutcome.Paused`, `StepOutcome.Succeeded`, `StepOutcome.Terminated`.
