# StepOptions

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepOptions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepOptions.java).

## The type

What a run adds to one step beyond the retry policy: the step's own try limits, and a person's note for its first attempt after they sent it back.

Public surface:

- `StepOptions(List<TryLimit> tryLimits, String note)`
- `static StepOptions none()`: No try limits and no note: the retry policy alone decides.

## Training

1. What is `StepOptions` responsible for?
2. Which methods does `StepOptions` expose?
3. Which project types use `StepOptions`?

### Answers

1. What a run adds to one step beyond the retry policy: the step's own try limits, and a person's note for its first attempt after they sent it back.
2. `none`.
3. [HumanGate](../run/HumanGate.md), [RunCoordinator](../run/RunCoordinator.md), [RunPass](../../adapter/graph/RunPass.md) and [StepRunner](StepRunner.md).
