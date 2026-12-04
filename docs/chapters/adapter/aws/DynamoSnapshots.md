# DynamoSnapshots

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoSnapshots.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoSnapshots.java).

## The type

Embabel process snapshots in DynamoDB: each process's newest snapshot is one versioned document, its fields in the head and its payload in the body. A save writes it only while the stored version is still the one expected. Two sparse indexes find a parent's children and the waiting processes; they are read eventually, so a reader checks each against the snapshot it names.

Public surface:

- `DynamoSnapshots(DynamoMemoryTables tables)`
- `StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion)`
- `SerializedAgentProcessSnapshot findLatestByProcessId(String processId)`
- `List<SerializedAgentProcessSnapshot> findByParentId(String parentId)`
- `void delete(String processId)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. DynamoSnapshots uses `AttributeValue` in this file.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `DynamoSnapshots`: `AgentProcessStatusCode` in `save` and `waiting`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `DynamoSnapshots`: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `DynamoSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId` and `findByParentId`.

## Training

1. What is `DynamoSnapshots` responsible for?
2. Which methods does `DynamoSnapshots` expose?
3. Which suite tests `DynamoSnapshots`?
4. Which Embabel pieces does `DynamoSnapshots` use, and where?

### Answers

1. Embabel process snapshots in DynamoDB: each process's newest snapshot is one versioned document, its fields in the head and its payload in the body.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSnapshotsIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSnapshotsIT.java) runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md) against `DynamoSnapshots`.
4. Embabel process repository: `AgentProcessStatusCode` in `save` and `waiting`. Embabel snapshot store: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `DynamoSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId` and `findByParentId`.
