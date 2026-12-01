# RunMemory

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunMemory.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunMemory.java).

## The type

What a run does with memory that outlives it: draw on it when the run first starts, add to it when the run completes. Both must be safe to repeat, because a run that stopped between the work and recording its status does the work again when it resumes.

Public surface:

- `default void started(RunBoard board, List<ContextId> contexts)`: Draws on the contexts' memory when the run first starts.
- `default void completed(RunBoard board, List<ContextId> contexts)`: Adds what the completed run learned to the contexts' memory.
- `static RunMemory none()`: Memory that does nothing at either end.
- `static RunMemory all(List<RunMemory> memories)`: Each memory in list order; one that throws stops the ones after it.

Implemented by [ContextRunMemory](ContextRunMemory.md) and [LongTermRunMemory](LongTermRunMemory.md).

## Training

1. What is `RunMemory` responsible for?
2. Which methods does `RunMemory` expose?
3. Which classes implement `RunMemory`?

### Answers

1. What a run does with memory that outlives it: draw on it when the run first starts, add to it when the run completes.
2. `started`, `completed`, `none`, `all`.
3. `ContextRunMemory`, `LongTermRunMemory`.
