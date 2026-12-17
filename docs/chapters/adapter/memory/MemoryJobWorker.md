# MemoryJobWorker

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/MemoryJobWorker.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/MemoryJobWorker.java).

## The type

Does the `MemoryJob`s run ends leave, on one daemon thread, off the passes that left them. For each index entry it takes the work's turn in `PassLocks`, so it never runs beside a pass of that work or another instance's worker, calls `RunMemory.finished` for every job on the board that is not done, marks each done, and clears the entry. A job that throws is tried again on the next poll; one that failed `TRIES` times in this process is marked given up, with its failure, so it does not come back forever. A crash leaves the entry to the next poll, here or on another instance, which may do a job twice; `RunMemory` allows it.

Public surface:

- `Duration POLL = Duration.ofSeconds(1)`: How long an idle worker waits before reading the index again.
- `MemoryJobWorker(BoardMemoryJobs jobs, RunMemory runMemory, PassLocks locks, MemoryStore memory, MemoryCodec codec, boolean enabled)`
- `int drain()`: Does the jobs of every index entry, oldest first.
- `void start()`
- `void stop()`
- `boolean isRunning()`
- `boolean isAutoStartup()`: Tests that drive the jobs themselves leave the thread off and call `drain`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. MemoryJobWorker uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MemoryJobWorker implements `SmartLifecycle`.

## Training

1. What is `MemoryJobWorker` responsible for?
2. Which methods does `MemoryJobWorker` expose?
3. What does the test `aRunningWorkerPollsUntilAJobArrivesAndTriesAgainAfterTheIndexCouldNotBeRead` cover?

### Answers

1. Does the `MemoryJob`s run ends leave, on one daemon thread, off the passes that left them.
2. `drain`, `start`, `stop`, `isRunning`, `isAutoStartup`.
3. `aRunningWorkerPollsUntilAJobArrivesAndTriesAgainAfterTheIndexCouldNotBeRead` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/MemoryJobWorkerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/MemoryJobWorkerTest.java): The end is written in the work's turn, as a pass writes it, so the worker never reads an index entry whose job is still on its way. Other tests in that file: `eachJobIsDoneInItsWorksTurnThroughFinishedThenMarkedDoneAndItsIndexEntryCleared`, `anIndexEntryWhoseEndWasNeverWrittenIsClearedWithoutAJob`, `aJobThatFailsStaysForTheNextDrainAndTheJobsAfterItAreStillDone`, `aJobThatKeepsFailingIsGivenUpWithWhySoItDoesNotComeBack`, `aWorkerStoppedDuringAJobFinishesItAndThenStops`, `aDisabledWorkerStartsNoThread`.
