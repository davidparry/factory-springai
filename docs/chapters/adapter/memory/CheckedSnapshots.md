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

- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `CheckedSnapshots`: `AgentProcessPersistenceException` in `call`; `AgentProcessSnapshotStore`, which `CheckedSnapshots` implements, and in `store`, the constructor and `of`; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId` and `findByParentId`; `StoredSnapshotMetadata` in `save`.

## Training

1. What is `CheckedSnapshots` responsible for?
2. Which methods does `CheckedSnapshots` expose?
3. Which project types use `CheckedSnapshots`?
4. Which Embabel pieces does `CheckedSnapshots` use, and where?

### Answers

1. A backend's snapshot store and index, whose failures name the process they were reading or writing and keep the driver's error as their cause, but never quote a payload.
2. `of`, `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [CheckedContexts](CheckedContexts.md), [CosmosMemoryAutoConfiguration](../azure/CosmosMemoryAutoConfiguration.md), [DynamoMemoryAutoConfiguration](../aws/DynamoMemoryAutoConfiguration.md), [JdbcMemoryAutoConfiguration](../jdbc/JdbcMemoryAutoConfiguration.md), [MongoMemoryAutoConfiguration](../mongodb/MongoMemoryAutoConfiguration.md), [RedisMemoryAutoConfiguration](../redis/RedisMemoryAutoConfiguration.md) and [UnreachableBackendContract](../../contract/UnreachableBackendContract.md).
4. Embabel snapshot store: `AgentProcessPersistenceException` in `call`; `AgentProcessSnapshotStore`, which `CheckedSnapshots` implements, and in `store`, the constructor and `of`; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId` and `findByParentId`; `StoredSnapshotMetadata` in `save`.
