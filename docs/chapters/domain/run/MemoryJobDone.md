# MemoryJobDone

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/MemoryJobDone.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/MemoryJobDone.java).

## The type

Marks the `MemoryJob` at sequence `job` of the same board as done: one entry of the `MemoryId.MEMORY_JOBS` slice. A job given up after failing again and again is marked too, with why, so it is not tried forever.

Public surface:

- `MemoryJobDone(long job, String failure, long doneAtMillis)`
- `boolean succeeded()`: Whether the job was done rather than given up.

## Training

1. What is `MemoryJobDone` responsible for?
2. Which methods does `MemoryJobDone` expose?
3. Which project types use `MemoryJobDone`?

### Answers

1. Marks the `MemoryJob` at sequence `job` of the same board as done: one entry of the `MemoryId.MEMORY_JOBS` slice.
2. `succeeded`.
3. [BoardMemoryJobs](BoardMemoryJobs.md).
