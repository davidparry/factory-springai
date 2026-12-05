# ImprovementStoreContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ImprovementStoreContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ImprovementStoreContract.java).

## The type

What every `ImprovementStore` must do: keep a pass's turns in order, lease a pending pass to one worker at a time, replace a judgment of the same agent, and drop passes by age.

Package-private and protected members:

- `protected Instant NOON = Instant.parse("2026-11-23T12:00:00Z")`
- `protected abstract ImprovementStore newStore()`: A store on the shared backend.
- `protected abstract ImprovementStore anotherStore()`: Another handle on the same rows `newStore()` just opened.

Tests every implementation runs:

- `turnsAreAppendedInOrder`: Turns are appended in order.
- `aSecondWorkerDoesNotTakeALeasedPass`: A second worker does not take a leased pass.
- `aLeaseCanBeTakenAgainAfterItEndsOrIsReleased`: A lease can be taken again after it ends or is released.
- `anExpiredLeaseCanBeTaken`: An expired lease can be taken.
- `aJudgmentOfTheSameAgentReplacesTheEarlierOne`: A judgment of the same agent replaces the earlier one.
- `replacingAJudgmentStoresTheBranchAndDiffWithoutAnotherTurn`: Replacing a judgment stores the branch and diff without another turn.
- `recentJudgmentsAreNewestFirst`: Recent judgments are newest first.
- `aSweepDropsPassesOpenedBeforeTheCutoff`: A sweep drops passes opened before the cutoff.
- `deletingASuggestionDropsItsJudgmentAndTheLastOneDropsTheReplay`: Deleting a suggestion drops its judgment and the last one drops the replay.
- `onlyAnOpenPassIsFinishedAndOnlyAKnownPassIsJudged`: Only an open pass is finished and only a known pass is judged.
- `aTurnOrAJudgmentForAPassNeverOpenedIsRefused`: A turn or a judgment for a pass never opened is refused.
- `anOpenPassHasNoStatusUntilItFinishes`: An open pass has no status until it finishes.
- `aSuggestionIsDeletedByItsAgentAndRecentJudgmentsNeedALimit`: A suggestion is deleted by its agent and recent judgments need a limit.
- `aDiscardedPassIsGoneAndAJudgedPassStays`: A discarded pass is gone and a judged pass stays.

Run by [InMemoryImprovementStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryImprovementStoreTest.java) in `factory-test-contracts` and [JdbcImprovementStoreIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStoreIT.java) in `backends/factory-jdbc`.

The port it proves is [ImprovementStore](../domain/improvement/ImprovementStore.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. ImprovementStoreContract uses `Test` in this file.

## Training

1. What is `ImprovementStoreContract` responsible for?
2. Which tests does `ImprovementStoreContract` run against each implementation?
3. Which test classes run `ImprovementStoreContract`?

### Answers

1. What every `ImprovementStore` must do: keep a pass's turns in order, lease a pending pass to one worker at a time, replace a judgment of the same agent, and drop passes by age.
2. `turnsAreAppendedInOrder`, `aSecondWorkerDoesNotTakeALeasedPass`, `aLeaseCanBeTakenAgainAfterItEndsOrIsReleased`, `anExpiredLeaseCanBeTaken`, `aJudgmentOfTheSameAgentReplacesTheEarlierOne`, `replacingAJudgmentStoresTheBranchAndDiffWithoutAnotherTurn`, `recentJudgmentsAreNewestFirst`, `aSweepDropsPassesOpenedBeforeTheCutoff`, `deletingASuggestionDropsItsJudgmentAndTheLastOneDropsTheReplay`, `onlyAnOpenPassIsFinishedAndOnlyAKnownPassIsJudged`, `aTurnOrAJudgmentForAPassNeverOpenedIsRefused`, `anOpenPassHasNoStatusUntilItFinishes`, `aSuggestionIsDeletedByItsAgentAndRecentJudgmentsNeedALimit`, `aDiscardedPassIsGoneAndAJudgedPassStays`.
3. [InMemoryImprovementStoreTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryImprovementStoreTest.java) in `factory-test-contracts` and [JdbcImprovementStoreIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStoreIT.java) in `backends/factory-jdbc`. Each extends it and supplies its own subject.
