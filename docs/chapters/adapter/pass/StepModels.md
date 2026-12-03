# StepModels

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/StepModels.java).

## The type

Picks the model a step's prompt goes to, for the agent its pack names.

Annotations: `@FunctionalInterface`.

Public surface:

- `PromptRunner prompt(OperationContext context, AgentPack pack)`
- `default Optional<String> available(AgentPack pack)`: The model `pack`'s next call would go to, or empty when none of its role's models is free of a cooldown and a spent budget, or the role does not say.

Implemented by [RoleStepModels](../llm/RoleStepModels.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `StepModels.prompt` uses `OperationContext`.

## Training

1. What is `StepModels` responsible for?
2. Which methods does `StepModels` expose?
3. Which classes implement `StepModels`?

### Answers

1. Picks the model a step's prompt goes to, for the agent its pack names.
2. `prompt`, `available`.
3. `RoleStepModels`.
