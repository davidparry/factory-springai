# BoardPassLocks

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/BoardPassLocks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/BoardPassLocks.java).

## The type

Pass locks kept as leases on each work's lease board, in the board store every instance shares, so the instances take turns on a work; threads in one instance first take turns on a local lock, and only the outermost hold takes the lease. A lease is an entry in `MemoryId.PASS_LEASES` naming the instance that holds it and when it runs out. An instance takes the turn by appending its lease at the head it read once the newest lease has run out, so of two instances that try together one writes and the other reads again. A lease outlives a holder that dies by at most `lease`; a live holder renews it every third of that, so a long pass keeps its turn, and gives it back when the pass returns or throws. A waiter pauses 50 ms through its `Sleeper` between reads of the board. A lease that ran out is still renewed while no other instance took it. A new holder installs a fresh fence on the work board before running; the previous holder can no longer write there. Renewals still use only the legacy lease board, leaving in-progress board snapshots valid. The lease's stored shape and reserved board are unchanged. Drain older processes before enabling fencing: older code takes the same lease but does not publish or honor the work fence.

Public surface:

- `BoardPassLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, Duration lease)`: For callers without shared checkouts.
- `BoardPassLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, Duration lease, Path sandbox)`: `sandbox` must be the same checkout root the driver uses, when there is one.
- `<T> T withLock(WorkId work, Supplier<T> pass)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. BoardPassLocks uses `Logger` in this file.

## Training

1. What is `BoardPassLocks` responsible for?
2. Which methods does `BoardPassLocks` expose?
3. What does the test `aPassRunsHoldingItsWorksTurnOnTheLeaseBoardAndGivesItBackAfter` cover?

### Answers

1. Pass locks kept as leases on each work's lease board, in the board store every instance shares, so the instances take turns on a work; threads in one instance first take turns on a local lock, and only the outermost hold takes the lease.
2. `withLock`, `close`.
3. `aPassRunsHoldingItsWorksTurnOnTheLeaseBoardAndGivesItBackAfter` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/BoardPassLocksTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/BoardPassLocksTest.java) is the first test of `BoardPassLocks`. It exercises the behavior named by that method: a pass runs holding its works turn on the lease board and gives it back after. Other tests in that file: `aNestedHoldOnTheSameWorkTakesTheTurnOnce`, `successiveHoldsByOneInstanceUseDifferentTokens`, `aFailedFencePublicationGivesBackTheLeaseBeforeRethrowing`, `repeatedFenceConflictsExhaustTheRetriesWithoutOverwritingCompetingWrites`, `aDisplacedClaimantCannotPublishItsTokenOverTheNewOwner`, `twoInstancesOnOneStoreTakeTurnsButOtherWorksDoNot`, `anotherThreadOfTheSameInstanceWaitsForTheHolder`, `aTurnWhoseHolderDiedIsTakenOnceItRunsOut`, `aHolderRenewsItsTurnWhileItsPassRuns`, `aTurnThatRanOutButNobodyTookIsRenewedQuietly`, `aTurnLostWhileThePassRunsIsReportedOnceAndLeftToItsNewHolder`, `aRenewalThatFailsIsReportedAndThePassGoesOn`, `aRenewalThatEndsAfterItsHoldStaysQuiet`, `aWriteThatMovedTheBoardFirstIsReadAgain`, `aGiveBackThatLosesTheWriteReadsTheBoardAgain`, `aGiveBackThatKeepsLosingTheWriteIsReported`, `aTurnThatCannotBeTakenFailsThePassAndFreesTheLocalLock`, `aTurnThatCannotBeGivenBackIsReportedAndThisInstanceTakesItAgainAtOnce`, `thePassThrowingStillGivesTheTurnBack`, `aWaiterPausesThroughItsSleeperUntilTheTurnIsFree`, `aLiveForeignLeaseKeepsTheWaiterOutOfTheSandbox`, `aWaiterInterruptedBeforeItsTurnGivesUp`, `closedLocksGiveBackTheTurnTheyTookAndRefuse`, `aLeaseTooShortToRenewIsRefused`.
