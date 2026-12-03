# ContextPromotion

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/ContextPromotion.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/ContextPromotion.java).

## The type

Copies the answers a person gave a run into each memory context the run read, once the run completes, so the next run on that context starts with them. An answer the context holds already is not copied twice.

Public surface:

- `ContextPromotion(ContextRepository contexts)`
- `void promote(Blackboard board)`: Copies the person's answers on `board` into every context the run started from.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `ContextPromotion` constructor takes `ContextRepository`.

## Training

1. What is `ContextPromotion` responsible for?
2. Which methods does `ContextPromotion` expose?
3. Which project types use `ContextPromotion`?

### Answers

1. Copies the answers a person gave a run into each memory context the run read, once the run completes, so the next run on that context starts with them.
2. `promote`.
3. [PassEvents](PassEvents.md) and [RunConfig](../../config/RunConfig.md).
