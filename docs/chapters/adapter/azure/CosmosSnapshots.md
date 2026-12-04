# CosmosSnapshots

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosSnapshots.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosSnapshots.java).

## The type

Embabel process snapshots in Cosmos DB: one document per process, its newest snapshot, whose id is the process id. A save replaces it only while the stored version is still the one expected, with the ETag it was read with.

Public surface:

- `CosmosSnapshots(CosmosMemoryContainers containers)`
- `StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion)`
- `SerializedAgentProcessSnapshot findLatestByProcessId(String processId)`
- `List<SerializedAgentProcessSnapshot> findByParentId(String parentId)`
- `void delete(String processId)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient and CosmosContainer in gateway mode. A run's snapshot and a context are each one document, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. A proposition is one document in its context's partition. CosmosSnapshots uses `SqlParameter` in this file.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `CosmosSnapshots`: `AgentProcessStatusCode` in `waiting`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `CosmosSnapshots`: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `CosmosSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId`, `findByParentId` and `document`.

## Training

1. What is `CosmosSnapshots` responsible for?
2. Which methods does `CosmosSnapshots` expose?
3. What does the test `aSaveThatLosesTheReplaceToAnotherWriterIsRefused` cover?
4. Which Embabel pieces does `CosmosSnapshots` use, and where?

### Answers

1. Embabel process snapshots in Cosmos DB: one document per process, its newest snapshot, whose id is the process id.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. `aSaveThatLosesTheReplaceToAnotherWriterIsRefused` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsTest.java) is the first test of `CosmosSnapshots`. It exercises the behavior named by that method: a save that loses the replace to another writer is refused. Other tests in that file: `aSaveExpectingAProcessThatIsGoneIsRefusedWithoutWriting`. [CosmosSnapshotsIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsIT.java) also runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md).
4. Embabel process repository: `AgentProcessStatusCode` in `waiting`. Embabel snapshot store: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `CosmosSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId`, `findByParentId` and `document`.
