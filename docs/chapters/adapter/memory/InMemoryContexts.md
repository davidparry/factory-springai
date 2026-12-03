# InMemoryContexts

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContexts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContexts.java).

## The type

Contexts in this JVM's memory, for local runs and tests. Unlike Embabel's in-memory repository it drops nothing, because a run's memory contexts and every link's index live here; and like every factory backend it saves a context only at the version it was read at.

Public surface:

- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. InMemoryContexts implements `ContextRepository`.

## Training

1. What is `InMemoryContexts` responsible for?
2. Which methods does `InMemoryContexts` expose?
3. Which project types use `InMemoryContexts`?

### Answers

1. Contexts in this JVM's memory, for local runs and tests.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [MemoryConfig](../../config/MemoryConfig.md).
