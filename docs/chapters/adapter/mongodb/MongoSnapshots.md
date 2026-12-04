# MongoSnapshots

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoSnapshots.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoSnapshots.java).

## The type

Embabel process snapshots in MongoDB: one document per process, its newest snapshot, keyed by the process id. A save replaces it only while the stored version is still the one expected.

Public surface:

- `MongoSnapshots(MongoMemoryCollections collections)`
- `StoredSnapshotMetadata save(SerializedAgentProcessSnapshot snapshot, Long expectedVersion)`
- `SerializedAgentProcessSnapshot findLatestByProcessId(String processId)`
- `List<SerializedAgentProcessSnapshot> findByParentId(String parentId)`
- `void delete(String processId)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a context save replaces its document only while the stored version is still the one expected, and a proposition is one document keyed by its id, indexed by its context. MongoSnapshots uses `Document` in this file.
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `MongoSnapshots`: `AgentProcessStatusCode` in `waiting`.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `MongoSnapshots`: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `MongoSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId`, `findByParentId` and `document`.

## Training

1. What is `MongoSnapshots` responsible for?
2. Which methods does `MongoSnapshots` expose?
3. Which suite tests `MongoSnapshots`?
4. Which Embabel pieces does `MongoSnapshots` use, and where?

### Answers

1. Embabel process snapshots in MongoDB: one document per process, its newest snapshot, keyed by the process id.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSnapshotsIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSnapshotsIT.java) runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md) against `MongoSnapshots`.
4. Embabel process repository: `AgentProcessStatusCode` in `waiting`. Embabel snapshot store: `AgentProcessPersistenceException` and `StoredSnapshotMetadata` in `save`; `AgentProcessSnapshotStore`, which `MongoSnapshots` implements; `SerializedAgentProcessSnapshot` in `save`, `findLatestByProcessId`, `findByParentId` and `document`.
