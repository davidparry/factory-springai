# RunLearning

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunLearning.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunLearning.java).

## The type

What a run that completed leaves in long-term memory.

Annotations: `@FunctionalInterface`.

Public surface:

- `void learned(AgentProcess process)`: Leaves what `process` learned in the contexts it ran on.
- `static RunLearning none()`: No long-term memory: a run leaves nothing.

Implemented by [LongTermLearning](../longterm/LongTermLearning.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `RunLearning.learned` uses `AgentProcess`.

## Training

1. What is `RunLearning` responsible for?
2. Which methods does `RunLearning` expose?
3. Which classes implement `RunLearning`?

### Answers

1. What a run that completed leaves in long-term memory.
2. `learned`, `none`.
3. `LongTermLearning`.
