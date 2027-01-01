# ApprovalResumeJobs

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ApprovalResumeJobs.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ApprovalResumeJobs.java).

## The type

An outbox for passing a human decision back to its run. The decision and its intent are one append. Because the store cannot list works, an index entry must exist before that append.

Public surface:

- `ApprovalResumeJobs(MemoryStore memory, MemoryCodec codec)`
- `List<Indexed> indexed()`
- `State state(Indexed entry)`: Rechecks the exact board append named by this entry.
- `boolean awaitingAppend(Indexed entry)`: Whether the reserved append can still succeed.
- `void clear(Indexed entry)`

Nested record `ApprovalResumeJobs.Job`: The work and request, at the exact head where the desk will record a decision.

- `Job(String work, String request, long expectedHead)`

Nested record `ApprovalResumeJobs.Indexed`:

- `Indexed(long sequence, Job job)`
- `WorkId work()`

Nested enum `ApprovalResumeJobs.State`:

- `UNCONFIRMED`
- `COMMITTED`
- `SUPERSEDED`

## Training

1. What is `ApprovalResumeJobs` responsible for?
2. Which methods does `ApprovalResumeJobs` expose?
3. What does the test `aPollBetweenIndexingAndTheBoardAppendCannotLoseTheDecision` cover?

### Answers

1. An outbox for passing a human decision back to its run.
2. `indexed`, `state`, `awaitingAppend`, `clear`.
3. `aPollBetweenIndexingAndTheBoardAppendCannotLoseTheDecision` in [factory-core/src/test/java/com/davidparry/factory/domain/run/ApprovalResumeJobsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/ApprovalResumeJobsTest.java) is the first test of `ApprovalResumeJobs`. It exercises the behavior named by that method: a poll between indexing and the board append cannot lose the decision. Other tests in that file: `aSupersededAppendCanBeClearedWithoutDrivingTheRun`, `anIntentAtTheReservedSequenceOnlyCommitsItsOwnJob`, `aRetryAtTheSameHeadReusesTheIndexReservation`, `aDecisionCannotBeRecordedWhenItsIndexCannotBeWritten`, `aPassThatThrowsAfterRecordingRunningCanBeRetried`, `workersWithStaleSnapshotsDoNotDriveAgainAndCanReenterTheSharedPassLock`, `anOlderApprovalDoesNotDriveANewerRequestWaitingAtTheSameStep`, `aCommittedApprovalWithoutAVisibleRequestDoesNotStartAnotherPass`, `aDifferentWaitDoesNotStartAnotherPass`, `aClarificationWaitDoesNotStartAnotherPass`, `anUnavailableObserverDoesNotUndoTheDecisionOrItsIntent`, `aPassThatReturnsToTheSameWaitDoesNotAcknowledgeTheDecision`, `aFailedAcknowledgementDoesNotRepeatAnAlreadyFinishedPass`.
