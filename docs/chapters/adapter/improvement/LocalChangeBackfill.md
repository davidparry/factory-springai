# LocalChangeBackfill

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/LocalChangeBackfill.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/LocalChangeBackfill.java).

## The type

Gives judgments that were stored before local branches existed a branch and a diff. It does not append another replay turn. A publishable edit is committed; every edit still gets a diff.

Public surface:

- `LocalChangeBackfill(ImprovementStore store, LocalChanges local)`
- `void fill()`: Walks the stored judgments once.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. LocalChangeBackfill uses `Logger` in this file.

## Training

1. What is `LocalChangeBackfill` responsible for?
2. Which methods does `LocalChangeBackfill` expose?
3. What does the test `anExistingJudgmentGainsABranchAndTheRemoteWarning` cover?

### Answers

1. Gives judgments that were stored before local branches existed a branch and a diff.
2. `fill`.
3. `anExistingJudgmentGainsABranchAndTheRemoteWarning` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/LocalChangeBackfillTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/LocalChangeBackfillTest.java) is the first test of `LocalChangeBackfill`. It exercises the behavior named by that method: an existing judgment gains a branch and the remote warning. Other tests in that file: `aFilledJudgmentIsLeftAloneAndOneThatFailsLeavesTheRestToBeFilled`.
