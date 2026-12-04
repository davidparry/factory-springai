# GraphRunDriver

Package `com.davidparry.factory.adapter.graph`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/graph/GraphRunDriver.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/graph/GraphRunDriver.java).

## The type

Drives a run's pass on a Spring AI Agent graph and writes to the board what `RunCoordinator` writes. `FactoryRoute` reads the next node from the board, so the graph keeps nothing of its own but the checkpoints `BoardCheckpointStore` keeps on the board. A pass resumes after the last node that completed, or routes from the start when the board has no checkpoint, so a run the coordinator left waiting goes on here, and the other way round.

Public surface:

- `GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate)`
- `RunResult run(RunRequest request)`: Drives one pass of the work's run and returns where it stopped.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Agent.** Agents with a run around them: hooks at a run's start and end, interceptors around each step, listeners on its events, and a run identification that resumes an interrupted or failed run where it stopped. It is experimental, at 0.8.0. Only the graph adapter and the configuration import it, and the board stays the run's record. GraphRunDriver uses `InteractionRequiredException` in this file.
- **Spring AI Agent checkpoints.** CheckpointFeature saves where a run stopped after each node it completes, and a CheckpointStore keeps the latest snapshot of each run. BoardCheckpointStore keeps it on the work's board. GraphRunDriver uses `CheckpointFeature` in this file.

## Training

1. What is `GraphRunDriver` responsible for?
2. Which methods does `GraphRunDriver` expose?
3. What does the test `aWaitingRunKeepsTheCheckpointOfItsLastNodeAndACompletedRunKeepsNone` cover?

### Answers

1. Drives a run's pass on a Spring AI Agent graph and writes to the board what `RunCoordinator` writes.
2. `run`.
3. `aWaitingRunKeepsTheCheckpointOfItsLastNodeAndACompletedRunKeepsNone` in [factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphRunDriverTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphRunDriverTest.java) is the first test of `GraphRunDriver`. It exercises the behavior named by that method: a waiting run keeps the checkpoint of its last node and a completed run keeps none. Other tests in that file: `aRunThatFailsKeepsNoCheckpoint`, `aPassAfterACrashResumesFromTheCheckpointOfTheLastNodeThatCompleted`, `aRunTheCoordinatorLeftWaitingGoesOnWithoutACheckpoint`, `aRunTheGraphLeftWaitingGoesOnUnderTheCoordinator`, `aFailureThatIsNotAStopReachesTheCallerAsItWasThrown`.
