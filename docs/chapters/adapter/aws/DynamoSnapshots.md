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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. DynamoSnapshots implements `AgentProcessSnapshotStore`.

## Training

1. What is `DynamoSnapshots` responsible for?
2. Which methods does `DynamoSnapshots` expose?
3. Which suite tests `DynamoSnapshots`?

### Answers

1. Embabel process snapshots in DynamoDB: each process's newest snapshot is one versioned document, its fields in the head and its payload in the body.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSnapshotsIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoSnapshotsIT.java) runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md) against `DynamoSnapshots`.
