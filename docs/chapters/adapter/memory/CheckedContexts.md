# CheckedContexts

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/CheckedContexts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/CheckedContexts.java).

## The type

A backend's contexts, whose failures name the context they were reading or writing and keep the driver's error as their cause, but never quote its objects. A refusal the repository means, a version that moved or a context over a size limit, is passed on as it is.

Public surface:

- `CheckedContexts(ContextRepository contexts)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. CheckedContexts implements `ContextRepository`.

## Training

1. What is `CheckedContexts` responsible for?
2. Which methods does `CheckedContexts` expose?
3. Which project types use `CheckedContexts`?

### Answers

1. A backend's contexts, whose failures name the context they were reading or writing and keep the driver's error as their cause, but never quote its objects.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [CosmosMemoryAutoConfiguration](../azure/CosmosMemoryAutoConfiguration.md), [DynamoMemoryAutoConfiguration](../aws/DynamoMemoryAutoConfiguration.md), [JdbcMemoryAutoConfiguration](../jdbc/JdbcMemoryAutoConfiguration.md), [MongoMemoryAutoConfiguration](../mongodb/MongoMemoryAutoConfiguration.md) and [RedisMemoryAutoConfiguration](../redis/RedisMemoryAutoConfiguration.md).
