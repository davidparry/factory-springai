# IntakeInbox

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/IntakeInbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/IntakeInbox.java).

## The type

HTTP deliveries on a single, discoverable board. The deduplication marker and the pending message are appended together. Once the pass returns, only the pending entry is hidden: the key stays taken. An interruption leaves pending work for the next poll, even in another process sharing a persistent store. This inbox does not change the delivery contract of `RunIntake`.

Public surface:

- `WorkId WORK = new WorkId("factory-intake-inbox")`: The inbox board is not a run.
- `IntakeInbox(MemoryStore memory, MemoryCodec codec, IntakePump pump, PassLocks locks)`
- `List<Boolean> enqueue(List<Delivery> deliveries)`: Validates all deliveries before storing any of them.
- `int drain(int max)`: Completes up to `max` deliveries.

Nested record `IntakeInbox.Delivery`: A deduplication key and the start or answer it identifies.

- `Delivery(String key, IntakeMessage message)`

## Training

1. What is `IntakeInbox` responsible for?
2. Which methods does `IntakeInbox` expose?
3. What does the test `aRestartRecoversAnAcceptedPayloadWithItsOriginalOwner` cover?

### Answers

1. HTTP deliveries on a single, discoverable board.
2. `enqueue`, `drain`.
3. `aRestartRecoversAnAcceptedPayloadWithItsOriginalOwner` in [factory-core/src/test/java/com/davidparry/factory/domain/run/IntakeInboxTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/IntakeInboxTest.java) is the first test of `IntakeInbox`. It exercises the behavior named by that method: a restart recovers an accepted payload with its original owner. Other tests in that file: `aReceiptLostAfterCommitDoesNotLeaveASecondPendingEntryOnRetry`, `aRacingCopyLosesTheInboxCasAndReturnsDuplicate`, `enqueueReportsTheLastConflictWithoutStoringTheDeliveryWhenRetriesRunOut`, `aFailureAfterWritingAnAnswerRetriesThePassWithoutAppendingItAgain`, `aFailedInboxAcknowledgmentCanResumeWithoutDuplicatingRequirements`, `acknowledgmentConflictsLeaveTheCompletedDeliveryPendingAfterTheLastRetry`, `aTargetBoardConflictRetriesTheInputAndItsMarkerTogether`, `theInboxCanHoldTheWorkTurnWhileTheLeasedDriverRuns`, `otherWorksAdvanceWhileAFailedWorkKeepsItsPendingOrder`, `aStaleSnapshotDoesNotRunOrCountACompletedDeliveryTowardTheDrainLimit`, `anInterruptedDrainLeavesTheDeliveryPendingAndPreservesTheInterrupt`, `aDecodeFailureIsReportedBeforeALaterPassFailureAndTheTailStillRuns`, `validationPrecedesAllWritesAndLegacyMarkersRemainDuplicates`.
