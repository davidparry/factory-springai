# LeaseContextLocks

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/LeaseContextLocks.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/LeaseContextLocks.java).

## The type

Context locks kept as leases in a store every instance shares, so the instances take turns on a context; threads in one instance first take turns on a local lock, and only the outermost hold takes the lease. A lease outlives a holder that dies by at most `lease`; a live holder renews it every third of that, so long work keeps its turn. Unlike the Postgres locks, the work's writes are not rolled back if it throws.

Public surface:

- `LeaseContextLocks(Leases leases, Clock clock, Duration lease, String store)`
- `void withLock(ContextId context, Runnable work)`
- `void close()`

Nested interface `LeaseContextLocks.Leases`: One store's leases, one per context; each change is a single conditional write.

- `boolean take(ContextId context, String owner, Instant now, Instant expiresAt)`: Gives `owner` the lease until `expiresAt` when nobody holds it, its holder's lease ran out before `now`, or `owner` holds it already.
- `boolean renew(ContextId context, String owner, Instant expiresAt)`: Moves the expiry of `owner`'s lease to `expiresAt`.
- `void release(ContextId context, String owner)`: Ends `owner`'s lease, leaving one another owner took since alone.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. LeaseContextLocks uses `Logger` in this file.

## Training

1. What is `LeaseContextLocks` responsible for?
2. Which methods does `LeaseContextLocks` expose?
3. What does the test `theWorkRunsHoldingTheLeaseAndGivesItBackAfter` cover?

### Answers

1. Context locks kept as leases in a store every instance shares, so the instances take turns on a context; threads in one instance first take turns on a local lock, and only the outermost hold takes the lease.
2. `withLock`, `close`.
3. `theWorkRunsHoldingTheLeaseAndGivesItBackAfter` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/LeaseContextLocksTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/LeaseContextLocksTest.java) is the first test of `LeaseContextLocks`. It exercises the behavior named by that method: the work runs holding the lease and gives it back after. Other tests in that file: `aNestedHoldOnTheSameContextTakesTheLeaseOnce`, `twoInstancesOnOneStoreTakeTurnsButOtherContextsDoNot`, `aLeaseWhoseHolderDiedIsTakenOnceItRunsOut`, `aHolderRenewsItsLeaseWhileItWorks`, `aLeaseLostWhileWorkingIsReported`, `aRenewalThatFailsIsReportedAndTheWorkGoesOn`, `aRenewalThatEndsAfterItsHoldStaysQuiet`, `aLeaseThatCannotBeTakenFailsTheWorkAndFreesTheLocalLock`, `aLeaseThatCannotBeGivenBackIsReportedNotThrown`, `theWorkThrowingStillGivesTheLeaseBack`, `aWaiterThatIsInterruptedGivesUp`, `closedLocksGiveBackTheLeaseTheyTookAndRefuse`, `aLeaseTooShortToRenewIsRefused`.
