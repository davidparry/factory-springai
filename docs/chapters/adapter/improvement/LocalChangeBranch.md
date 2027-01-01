# LocalChangeBranch

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/LocalChangeBranch.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/LocalChangeBranch.java).

## The type

Commits an allowlisted edit with git plumbing. `hash-object`, `mktree`, `commit-tree`, and `update-ref` write the object database and one `improve/` ref. They do not check out a branch, and they do not change the index or the working tree.

Public surface:

- `LocalChangeBranch(Path repository)`
- `static Path repository(Path start)`: The git root at `start`, or `start` itself when no `.git` is found walking up.
- `Prepared prepare(String work, String agent, List<FileEdit> edits)`
- `String preview(List<FileEdit> edits)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. LocalChangeBranch uses `Logger` in this file.

## Training

1. What is `LocalChangeBranch` responsible for?
2. Which methods does `LocalChangeBranch` expose?
3. What does the test `aBranchIsCreatedWithoutTouchingTheCheckout` cover?

### Answers

1. Commits an allowlisted edit with git plumbing.
2. `repository`, `prepare`, `preview`.
3. `aBranchIsCreatedWithoutTouchingTheCheckout` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/LocalChangeBranchTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/LocalChangeBranchTest.java) is the first test of `LocalChangeBranch`. It exercises the behavior named by that method: a branch is created without touching the checkout. Other tests in that file: `aPackFileThatIsNotTrackedInTheLocalBaseCannotCreateABranch`, `aDirectoryThatIsNotARepositoryStillReturnsADiff`, `theRepositoryIsTheNearestFolderWithGitOrTheStartWhenThereIsNone`, `anEditOutsideTheAllowlistIsNeitherBranchedNorPreviewed`, `theImproveBranchIsNotMovedWhileItIsCheckedOut`, `anEditToATrackedFileDiffsAgainstItAndAnUnchangedFileHasNoDiff`, `aWorktreesGitFileMarksTheRepositoryToo`, `anInterruptedOrStalledGitLeavesTheDiffAgainstTheTrackedFileAndNoBranch`, `aFileTooLargeOrNotUtf8IsPreviewedAsNew`, `emptyingATrackedFileCommitsAnEmptyBlobAndDiffsAwayItsLines`, `aConfigurationEditThatChangesAProtectedKeyIsNeitherBranchedNorPreviewed`, `aPackThatBelongsToAnotherAgentAndACodeEditAreHandled`, `aPreviewDoesNotFollowALinkOutOfTheRepository`, `blankPreparedTextIsNoText`.
