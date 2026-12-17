# MemoryJob

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/MemoryJob.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/MemoryJob.java).

## The type

The memory work a run's end calls for: one entry of the `MemoryId.MEMORY_JOBS` slice, written in the same append as the final `RunState`, so a run whose end is recorded has its job recorded too. The entry's sequence names the job. A worker does it off the pass, through `RunMemory.finished`, and appends a `MemoryJobDone` that names it.

Public surface:

- `MemoryJob(RunStatus status, List<String> publishTo, long endedAtMillis)`

## Training

1. What is `MemoryJob` responsible for?
2. How is a `MemoryJob` constructed?
3. What does the test `onlyARunThatEndedLeavesAJobAndItCannotEndBeforeTheEpoch` cover?

### Answers

1. The memory work a run's end calls for: one entry of the `MemoryId.MEMORY_JOBS` slice, written in the same append as the final `RunState`, so a run whose end is recorded has its job recorded too.
2. `MemoryJob(RunStatus status, List<String> publishTo, long endedAtMillis)`
3. `onlyARunThatEndedLeavesAJobAndItCannotEndBeforeTheEpoch` in [factory-core/src/test/java/com/davidparry/factory/domain/run/MemoryJobTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/MemoryJobTest.java) is the first test of `MemoryJob`. It exercises the behavior named by that method: only a run that ended leaves a job and it cannot end before the epoch. Other tests in that file: `aJobKeepsACopyOfWhereItsRunPublishesAndNoneMeansNone`, `aDoneMarkerNamesAJobAndSaysWhetherItWasDoneOrGivenUp`.
