# StepMemory

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepMemory.java).

## The type

What a step's prompt is given from long-term memory, as its pack's `long-term` block asks.

Annotations: `@FunctionalInterface`.

Public surface:

- `PromptRunner remember(PromptRunner runner, AgentPack pack, OperationContext context)`: `runner`, given what `pack` reads from the memory of the run on `context`.
- `static StepMemory none()`: No long-term memory: every prompt runs as it is.

Implemented by [LongTermStepMemory](../longterm/LongTermStepMemory.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `StepMemory.remember` uses `OperationContext`.

## Training

1. What is `StepMemory` responsible for?
2. Which methods does `StepMemory` expose?
3. Which classes implement `StepMemory`?

### Answers

1. What a step's prompt is given from long-term memory, as its pack's `long-term` block asks.
2. `remember`, `none`.
3. `LongTermStepMemory`.
