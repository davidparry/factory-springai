# MemoryJobs

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/MemoryJobs.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/MemoryJobs.java).

## The type

Records how a run ended together with the memory work the end calls for. `none()`, the default, records the end alone, so `RunMemory.finished` is never called. With `factory.memory.v2.jobs.enabled`, `BoardMemoryJobs` writes a `MemoryJob` in the same append as the end, and a worker does it off the pass.

Annotations: `@FunctionalInterface`.

Public surface:

- `void recordEnd(RunBoard board, RunState state, List<ContextId> publishTo)`: Records `state`, a final one, with the job its end calls for.
- `static MemoryJobs none()`: The end alone, and no job.

Implemented by [BoardMemoryJobs](BoardMemoryJobs.md).

## Training

1. What is `MemoryJobs` responsible for?
2. Which methods does `MemoryJobs` expose?
3. Which classes implement `MemoryJobs`?

### Answers

1. Records how a run ended together with the memory work the end calls for.
2. `recordEnd`, `none`.
3. `BoardMemoryJobs`.
