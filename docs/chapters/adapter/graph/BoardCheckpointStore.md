# BoardCheckpointStore

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/BoardCheckpointStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/BoardCheckpointStore.java).

## The type

Keeps each run's checkpoint on its work's board, in the `MemoryId.CHECKPOINTS` slice, so the board stays the run's record and a run resumes on whichever process reads it next. A run's id is its work's id. Saving appends the snapshot, and the newest wins. Deleting hides every snapshot the run has, so a run driven again starts from scratch.

Public surface:

- `int MAX_SNAPSHOT_BYTES = MemoryStore.MAX_PAYLOAD_BYTES`: The most bytes of JSON one snapshot may take.
- `Producer PRODUCER = Producer.source("checkpoints")`
- `BoardCheckpointStore(MemoryStore memory)`
- `void save(RunIdentification runId, ResumeState snapshot)`
- `ResumeState getLatestSnapshot(RunIdentification runId)`
- `void delete(RunIdentification runId)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter, the configuration and the A2A server import it, and the board stays the run's record. `BoardCheckpointStore.save` uses `ResumeState`.
- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. The A2A server keeps its tasks' snapshots in memory, as the SDK keeps the tasks. BoardCheckpointStore implements `CheckpointStore`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. BoardCheckpointStore uses `JsonMapper` in this file.

## Training

1. What is `BoardCheckpointStore` responsible for?
2. Which methods does `BoardCheckpointStore` expose?
3. What does the test `aSnapshotIsKeptOnTheWorksBoardAndTheNewestIsReadBack` cover?

### Answers

1. Keeps each run's checkpoint on its work's board, in the `MemoryId.CHECKPOINTS` slice, so the board stays the run's record and a run resumes on whichever process reads it next.
2. `save`, `getLatestSnapshot`, `delete`.
3. `aSnapshotIsKeptOnTheWorksBoardAndTheNewestIsReadBack` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/BoardCheckpointStoreTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/BoardCheckpointStoreTest.java) is the first test of `BoardCheckpointStore`. It exercises the behavior named by that method: a snapshot is kept on the works board and the newest is read back. Other tests in that file: `aRunWithNoCheckpointOrOnlyOtherEntriesHasNoSnapshot`, `deletingHidesEveryCheckpoint`, `aSnapshotOverTheLimitIsRefusedNamingTheWorkAndTheSizeButNotTheContent`, `aSaveThatFindsTheBoardMovedIsMadeAgainAtTheNewHead`, `aDeleteThatFindsTheBoardMovedHidesAtTheNewHead`, `aTakeoverBetweenTheFenceCheckAndAppendCannotPublishAStaleSnapshot`, `aTakeoverBetweenTheFenceCheckAndHideCannotDeleteCheckpoints`, `aBoardThatKeepsMovingFailsTheSaveAfterItsTries`, `needsAStoreARunAndASnapshot`.
