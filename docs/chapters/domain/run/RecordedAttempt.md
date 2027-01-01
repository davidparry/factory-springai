# RecordedAttempt

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RecordedAttempt.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RecordedAttempt.java).

## The type

A `StepAttempt` with the board entry that holds it.

Public surface:

- `RecordedAttempt(MemoryEntry entry, StepAttempt attempt)`

## Training

1. What is `RecordedAttempt` responsible for?
2. How is a `RecordedAttempt` constructed?
3. Which project types use `RecordedAttempt`?

### Answers

1. A `StepAttempt` with the board entry that holds it.
2. `RecordedAttempt(MemoryEntry entry, StepAttempt attempt)`
3. [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [AssuredRoute](../../adapter/graph/AssuredRoute.md), [EpisodeRecorder](../episodic/EpisodeRecorder.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md), [HumanGate](HumanGate.md), [NodeCheck](../../adapter/graph/NodeCheck.md), [RunBoard](RunBoard.md), [RunPass](../../adapter/graph/RunPass.md) and 2 more.
