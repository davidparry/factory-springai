# NextStep

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/NextStep.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/NextStep.java).

## The type

What the run policy says to do next: run a step, wait, complete the run or escalate it.

Nested record `NextStep.Run`: Run an agent on the input the policy chose for this step.

- `Run(StepKey key, AgentId agent, I input, Class<I> inputType, Class<O> outputType)`

Nested record `NextStep.Wait`: Wait for new input: the pass ends as `RunStatus.WAITING` with `reason`.

- `Wait(String reason)`

Nested record `NextStep.Complete`: Complete the run: its memory is promoted, then it is recorded COMPLETED and archived.

- `Complete()`

Nested record `NextStep.Escalate`: Hand the run to a person: it stops as `RunStatus.ESCALATED` with `reason`.

- `Escalate(String reason)`

Implemented by [NextStep.Complete](NextStep.md), [NextStep.Escalate](NextStep.md), [NextStep.Run](NextStep.md) and [NextStep.Wait](NextStep.md).

## Training

1. What is `NextStep` responsible for?
2. Which types does `NextStep` nest?
3. Which classes implement `NextStep`?

### Answers

1. What the run policy says to do next: run a step, wait, complete the run or escalate it.
2. `Run`, `Wait`, `Complete`, `Escalate`.
3. `NextStep.Complete`, `NextStep.Escalate`, `NextStep.Run`, `NextStep.Wait`.
