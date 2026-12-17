# BoardMemoryJobs

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/BoardMemoryJobs.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/BoardMemoryJobs.java).

## The type

Memory jobs kept on the boards: a run's end writes its `MemoryJob` in the same append as the final status, and the job is done later, off the pass, by whoever drains these jobs. `MemoryStore` cannot list works, so the index is a board of its own, `WORK`: one `MemoryId.MEMORY_JOBS` entry per run end, naming the work. It is written before the job, so no job is written that the index does not name, and hidden once its work holds no job that is not done, including when the end it announced was never written. Each index write passes the head it read and is tried again on a `MemoryConflictException`, so processes that share a store keep one index.

Public surface:

- `WorkId WORK = new WorkId("factory-memory-jobs")`: The work the index is kept on.
- `BoardMemoryJobs(MemoryStore memory, MemoryCodec codec, Clock clock)`
- `static boolean reserved(WorkId work)`: Whether `work` is the index rather than a run.
- `void recordEnd(RunBoard board, RunState state, List<ContextId> publishTo)`
- `List<Indexed> indexed()`: The index, oldest first: one entry per run end whose work may still hold a job that is not done.
- `List<Pending> pending(WorkId work)`: The jobs on `work`'s board that are not marked done, oldest first.
- `void done(WorkId work, long job, String failure)`: Marks the job at sequence `job` of `work`'s board done, or given up when `failure` says why.
- `void clear(Indexed indexed)`: Hides the index entry `indexed`; hiding it again changes nothing.

Nested record `BoardMemoryJobs.Indexed`: One index entry: a run end of `work`, at `sequence` of the index.

- `Indexed(long sequence, WorkId work)`

Nested record `BoardMemoryJobs.Pending`: A job not yet done: the job, at `sequence` of its run's board.

- `Pending(long sequence, MemoryJob job)`

## Training

1. What is `BoardMemoryJobs` responsible for?
2. Which methods does `BoardMemoryJobs` expose?
3. What does the test `anEndIsIndexedFirstThenRecordedWithItsJobInOneAppend` cover?

### Answers

1. Memory jobs kept on the boards: a run's end writes its `MemoryJob` in the same append as the final status, and the job is done later, off the pass, by whoever drains these jobs.
2. `reserved`, `recordEnd`, `indexed`, `pending`, `done`, `clear`.
3. `anEndIsIndexedFirstThenRecordedWithItsJobInOneAppend` in [factory-core/src/test/java/com/davidparry/factory/domain/run/BoardMemoryJobsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/BoardMemoryJobsTest.java) is the first test of `BoardMemoryJobs`. It exercises the behavior named by that method: an end is indexed first then recorded with its job in one append. Other tests in that file: `aJobMarkedDoneIsNoLongerPendingAndOneGivenUpKeepsWhy`, `aClearedIndexEntryIsGoneAndClearingItAgainChangesNothing`, `anIndexWriteThatConflictsIsTriedAgainAndOneThatKeepsConflictingWritesNoEnd`, `onlyTheIndexIsReserved`, `noJobsRecordTheEndAlone`.
