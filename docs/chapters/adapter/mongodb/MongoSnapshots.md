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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. MongoSnapshots implements `AgentProcessSnapshotStore`.

## Training

1. What is `MongoSnapshots` responsible for?
2. Which methods does `MongoSnapshots` expose?
3. Which suite tests `MongoSnapshots`?

### Answers

1. Embabel process snapshots in MongoDB: one document per process, its newest snapshot, keyed by the process id.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSnapshotsIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoSnapshotsIT.java) runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md) against `MongoSnapshots`.
