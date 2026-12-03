# StepTools

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepTools.java).

## The type

Gives a step's prompt the tools `pack` lists, with the checks on how the model calls them.

Annotations: `@FunctionalInterface`.

Public surface:

- `Equipped equip(PromptRunner runner, AgentPack pack, OperationContext context)`

Nested record `StepTools.Equipped`: A prompt with its tools.

- `Equipped(PromptRunner runner, Supplier<Optional<StepFailure>> shortfall)`

Implemented by [FactoryTools](../tools/FactoryTools.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `StepTools.equip` uses `OperationContext`.

## Training

1. What is `StepTools` responsible for?
2. Which methods does `StepTools` expose?
3. Which classes implement `StepTools`?

### Answers

1. Gives a step's prompt the tools `pack` lists, with the checks on how the model calls them.
2. `equip`.
3. `FactoryTools`.
