# ArchitectureFiles

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ArchitectureFiles.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ArchitectureFiles.java).

## The type

Reads a checkout into the files and marker texts `ArchitectureLayout` plans from. Build output and dependency directories are skipped. A marker is a build file or a readme, capped so a generated file cannot fill the index. The commit is `git rev-parse HEAD`, or `none` when the checkout is not a repository.

Public surface:

- `static Reading read(Path checkout)`: The commit, source files and marker texts of `checkout`.

Nested record `ArchitectureFiles.Reading`: One checkout as the layout sees it.

- `Reading(String commit, List<SourceFile> files, Map<String, String> markers)`

## Training

1. What is `ArchitectureFiles` responsible for?
2. Which methods does `ArchitectureFiles` expose?
3. What does the test `aCheckoutBecomesFilesMarkersAndACommitAndBuildOutputIsSkipped` cover?

### Answers

1. Reads a checkout into the files and marker texts `ArchitectureLayout` plans from.
2. `read`.
3. `aCheckoutBecomesFilesMarkersAndACommitAndBuildOutputIsSkipped` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ArchitectureFilesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ArchitectureFilesTest.java) is the first test of `ArchitectureFiles`. It exercises the behavior named by that method: a checkout becomes files markers and a commit and build output is skipped. Other tests in that file: `aGitCommitIsReadAndARepositoryWithNoCommitStaysNone`, `aMissingDirectoryAFileAndAnInterruptedReadDoNotWalk`, `anUnreadableFileAndAnUnreadableDirectoryFailTheRead`.
