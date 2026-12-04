# InMemorySnapshots

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemorySnapshots.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemorySnapshots.java).

## The type

Process snapshots in this JVM's memory, for local runs and tests. A run Embabel's runtime repository has dropped is restored from here, and a save is refused unless the stored version is the one it expects.

Public surface:

- `StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion)`
- `SerializedAgentProcessSnapshot findLatestByProcessId(String processId)`
- `List<SerializedAgentProcessSnapshot> findByParentId(String parentId)`
- `void delete(String processId)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `InMemorySnapshots`: `AgentProcessStatusCode` in `waiting`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `InMemorySnapshots`: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `InMemorySnapshots` implements; `SerializedAgentProcessSnapshot` in `latest`, `save`, `findLatestByProcessId`, `findByParentId` and `waiting`.

## Training

1. What is `InMemorySnapshots` responsible for?
2. Which methods does `InMemorySnapshots` expose?
3. Which suite tests `InMemorySnapshots`?
4. Which Embabel pieces does `InMemorySnapshots` use, and where?

### Answers

1. Process snapshots in this JVM's memory, for local runs and tests.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySnapshotsTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySnapshotsTest.java) runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md) against `InMemorySnapshots`.
4. Embabel process repository: `AgentProcessStatusCode` in `waiting`. Embabel snapshot store: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `InMemorySnapshots` implements; `SerializedAgentProcessSnapshot` in `latest`, `save`, `findLatestByProcessId`, `findByParentId` and `waiting`.
