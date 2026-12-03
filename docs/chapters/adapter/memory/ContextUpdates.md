# ContextUpdates

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextUpdates.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/ContextUpdates.java).

## The type

Changes one context and saves it, reading it again when another writer saved it first, so every writer's objects end up in it.

Public surface:

- `static void update(ContextRepository contexts, String id, Predicate<Context> change)`: Applies `change` to context `id`, an empty one when it does not exist yet, and saves it when `change` says it changed anything.
- `static Context replace(ContextRepository contexts, String id, List<?> objects)`: Replaces every object of context `id` with `objects`, in their order, and returns the context as saved, or `null` when there is no context `id`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `ContextUpdates.update` uses `Context`.

## Training

1. What is `ContextUpdates` responsible for?
2. Which methods does `ContextUpdates` expose?
3. Which project types use `ContextUpdates`?

### Answers

1. Changes one context and saves it, reading it again when another writer saved it first, so every writer's objects end up in it.
2. `update`, `replace`.
3. [ContextAdminController](../../admin/ContextAdminController.md), [ContextPromotion](../pass/ContextPromotion.md), [ContextRepositoryContract](../../contract/ContextRepositoryContract.md) and [HumanLinks](../human/HumanLinks.md).
