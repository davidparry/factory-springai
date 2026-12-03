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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. CosmosSnapshots implements `AgentProcessSnapshotStore`.

## Training

1. What is `CosmosSnapshots` responsible for?
2. Which methods does `CosmosSnapshots` expose?
3. What does the test `aSaveThatLosesTheReplaceToAnotherWriterIsRefused` cover?

### Answers

1. Embabel process snapshots in Cosmos DB: one document per process, its newest snapshot, whose id is the process id.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. `aSaveThatLosesTheReplaceToAnotherWriterIsRefused` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsTest.java) is the first test of `CosmosSnapshots`. It exercises the behavior named by that method: a save that loses the replace to another writer is refused. Other tests in that file: `aSaveExpectingAProcessThatIsGoneIsRefusedWithoutWriting`. [CosmosSnapshotsIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosSnapshotsIT.java) also runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md).
