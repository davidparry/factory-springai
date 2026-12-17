# RunMemory

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunMemory.java).

## The type

What a run does with memory that outlives it: draw on it when the run first starts, add to it when the run completes, and learn from how it ended, whatever the end. Each must be safe to repeat, because a run that stopped between the work and recording its status does the work again when it resumes, and a `MemoryJob` may be done twice.

Public surface:

- `default void started(RunBoard board, List<ContextId> contexts)`: Draws on the contexts' memory when the run first starts.
- `default void completed(RunBoard board, List<ContextId> contexts)`: Adds what the completed run learned to the contexts it publishes to.
- `default void finished(RunBoard board, List<ContextId> contexts, RunStatus status)`: Learns from a run that ended in `status`, a final one, completed or not.
- `static RunMemory none()`: Memory that does nothing at any end.
- `static RunMemory all(List<RunMemory> memories)`: Each memory in list order; one that throws stops the ones after it.

Implemented by [ContextRunMemory](ContextRunMemory.md), [EpisodeRecorder](../episodic/EpisodeRecorder.md) and [LongTermRunMemory](LongTermRunMemory.md).

## Training

1. What is `RunMemory` responsible for?
2. Which methods does `RunMemory` expose?
3. What does the test `everyMemoryHearsEachEndInListOrder` cover?

### Answers

1. What a run does with memory that outlives it: draw on it when the run first starts, add to it when the run completes, and learn from how it ended, whatever the end.
2. `started`, `completed`, `finished`, `none`, `all`.
3. `everyMemoryHearsEachEndInListOrder` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunMemoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunMemoryTest.java) is the first test of `RunMemory`. It exercises the behavior named by that method: every memory hears each end in list order. Other tests in that file: `aMemoryThatThrowsStopsTheOnesAfterIt`, `noMemoryDoesNothingAtAnyEnd`.
