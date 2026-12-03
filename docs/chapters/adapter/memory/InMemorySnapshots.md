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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. InMemorySnapshots implements `AgentProcessSnapshotStore`.

## Training

1. What is `InMemorySnapshots` responsible for?
2. Which methods does `InMemorySnapshots` expose?
3. Which suite tests `InMemorySnapshots`?

### Answers

1. Process snapshots in this JVM's memory, for local runs and tests.
2. `save`, `findLatestByProcessId`, `findByParentId`, `delete`, `waiting`.
3. [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySnapshotsTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemorySnapshotsTest.java) runs the 9 tests of [SnapshotStoreContract](../../contract/SnapshotStoreContract.md) against `InMemorySnapshots`.
