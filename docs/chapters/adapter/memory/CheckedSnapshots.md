# CheckedSnapshots

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/CheckedSnapshots.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/CheckedSnapshots.java).

## The type

A backend's snapshot store and index, whose failures name the process they were reading or writing and keep the driver's error as their cause, but never quote a payload. A refusal the store means, a version that moved or a snapshot over a size limit, is passed on as it is.

Public surface:

- `CheckedSnapshots(AgentProcessSnapshotStore store, SnapshotIndex index)`
- `static <S extends AgentProcessSnapshotStore & SnapshotIndex> CheckedSnapshots of(S store)`: A store that is its own index.
- `StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion)`
- `SerializedAgentProcessSnapshot findLatestByProcessId(String processId)`
- `List<SerializedAgentProcessSnapshot> findByParentId(String parentId)`
- `void delete(String processId)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. CheckedSnapshots implements `AgentProcessSnapshotStore`.

## Training

1. What is `CheckedSnapshots` responsible for?
2. Which methods does `CheckedSnapshots` expose?
3. Which project types use `CheckedSnapshots`?

### Answers

1. A backend's snapshot store and index, whose failures name the process they were reading or writing and keep the driver's error as their cause, but never quote a payload.
2. `of`, `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [CheckedContexts](CheckedContexts.md), [CosmosMemoryAutoConfiguration](../azure/CosmosMemoryAutoConfiguration.md), [DynamoMemoryAutoConfiguration](../aws/DynamoMemoryAutoConfiguration.md), [JdbcMemoryAutoConfiguration](../jdbc/JdbcMemoryAutoConfiguration.md), [MongoMemoryAutoConfiguration](../mongodb/MongoMemoryAutoConfiguration.md), [RedisMemoryAutoConfiguration](../redis/RedisMemoryAutoConfiguration.md) and [UnreachableBackendContract](../../contract/UnreachableBackendContract.md).
