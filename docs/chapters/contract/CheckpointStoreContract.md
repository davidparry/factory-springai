# CheckpointStoreContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/CheckpointStoreContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/CheckpointStoreContract.java).

## The type

What a run's checkpoints need from every `MemoryStore` adapter. A `BoardCheckpointStore` on the store reads back the newest snapshot of a run as it was saved, starts the run from scratch once its checkpoint is deleted, keeps each run's checkpoint apart, and holds the largest snapshot it takes. That one, `BoardCheckpointStore.MAX_SNAPSHOT_BYTES`, fits in a DynamoDB item, at most 400 KB, and in a Cosmos DB document, at most 2 MB, so each backend's test of this contract stores it there. Each memory backend's test extends this class and supplies an empty store through `newStore`.

Package-private and protected members:

- `protected Instant NOW = Instant.parse("2026-12-03T12:00:00Z")`
- `protected WorkId WORK = new WorkId("work-1")`
- `protected RunIdentification RUN = new RunIdentification(WORK.value(), WORK.value())`
- `protected abstract MemoryStore newStore(Clock clock)`: An empty store whose entries carry the time from `clock`.
- `protected static NodeResumeState snapshot(String node, String work)`: The snapshot a completed node leaves, its output naming `work`.
- `protected static NodeResumeState snapshotOf(int bytes, char fill)`: A snapshot whose JSON takes exactly `bytes`, padded with `fill`.

Tests every implementation runs:

- `aRunThatSavedNothingHasNoCheckpoint`: A run that saved nothing has no checkpoint.
- `theNewestSnapshotIsTheOneTheRunResumesFrom`: The newest snapshot is the one the run resumes from.
- `aSnapshotReadsBackAsItWasSaved`: A snapshot reads back as it was saved.
- `aSubgraphsSnapshotKeepsItsChild`: A subgraphs snapshot keeps its child.
- `aDeletedCheckpointStartsTheRunFromScratchAndLeavesTheRestOfTheBoard`: A deleted checkpoint starts the run from scratch and leaves the rest of the board.
- `deletingARunWithNoCheckpointWritesNothing`: Deleting a run with no checkpoint writes nothing.
- `eachRunsCheckpointIsKeptApart`: Each runs checkpoint is kept apart.
- `theLargestSnapshotTheStoreTakesIsStored`: The largest snapshot the store takes is stored.
- `aSnapshotOverTheLimitIsRefusedWithoutItsContentAndWritesNothing`: A snapshot over the limit is refused without its content and writes nothing.

Run by [InMemoryCheckpointStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryCheckpointStoreTest.java) in `factory-test-contracts`, [DynamoCheckpointStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoCheckpointStoreIT.java) in `backends/factory-aws`, [CosmosCheckpointStoreIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosCheckpointStoreIT.java) in `backends/factory-azure`, [JdbcCheckpointStoreIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcCheckpointStoreIT.java) in `backends/factory-jdbc`, [MongoCheckpointStoreIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoCheckpointStoreIT.java) in `backends/factory-mongodb` and [RedisCheckpointStoreIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisCheckpointStoreIT.java) in `backends/factory-redis`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. CheckpointStoreContract uses `BeforeEach` in this file.
- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. CheckpointStoreContract uses `ResumeState` in this file.
- **Spring AI `DefaultUsage`.** Spring AI's own Usage, holding the prompt and completion tokens a run has spent. A checkpoint carries one, so a resumed run counts what it spent before. CheckpointStoreContract uses `DefaultUsage` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. CheckpointStoreContract uses `JsonNode` in this file.

## Training

1. What is `CheckpointStoreContract` responsible for?
2. Which tests does `CheckpointStoreContract` run against each implementation?
3. Which test classes run `CheckpointStoreContract`?

### Answers

1. What a run's checkpoints need from every `MemoryStore` adapter.
2. `aRunThatSavedNothingHasNoCheckpoint`, `theNewestSnapshotIsTheOneTheRunResumesFrom`, `aSnapshotReadsBackAsItWasSaved`, `aSubgraphsSnapshotKeepsItsChild`, `aDeletedCheckpointStartsTheRunFromScratchAndLeavesTheRestOfTheBoard`, `deletingARunWithNoCheckpointWritesNothing`, `eachRunsCheckpointIsKeptApart`, `theLargestSnapshotTheStoreTakesIsStored`, `aSnapshotOverTheLimitIsRefusedWithoutItsContentAndWritesNothing`.
3. [InMemoryCheckpointStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryCheckpointStoreTest.java) in `factory-test-contracts`, [DynamoCheckpointStoreIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoCheckpointStoreIT.java) in `backends/factory-aws`, [CosmosCheckpointStoreIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosCheckpointStoreIT.java) in `backends/factory-azure`, [JdbcCheckpointStoreIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcCheckpointStoreIT.java) in `backends/factory-jdbc`, [MongoCheckpointStoreIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoCheckpointStoreIT.java) in `backends/factory-mongodb` and [RedisCheckpointStoreIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisCheckpointStoreIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
