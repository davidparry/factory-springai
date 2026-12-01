# Judgment

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/Judgment.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/Judgment.java).

## The type

How one agent did on one pass, and what should change. `pullRequest` is set only when a pull request was opened. `publishNote` says why one was not. `edits` are the files the judgment proposed. `branch` is the local git branch that holds an accepted edit, and `diff` is that change, kept even when no pull request was opened.

Public surface:

- `Judgment(String agent, Verdict verdict, ChangeKind changeKind, String suggestion, List<FileEdit> edits, String pullRequest, String publishNote, String branch, String diff)`
- `Judgment(String agent, Verdict verdict, ChangeKind changeKind, String suggestion, List<FileEdit> edits, String pullRequest)`
- `Judgment(String agent, Verdict verdict, ChangeKind changeKind, String suggestion, List<FileEdit> edits, String pullRequest, String publishNote)`
- `static Judgment instruction(String agent, Verdict verdict, String suggestion)`: A judgment that explains the change and does not open a pull request.
- `Judgment withPublish(String pullRequest, String publishNote)`: The same judgment with the pull request that was opened, or the note explaining why not.
- `Judgment withLocal(String branch, String diff)`: The same judgment with the local branch and the diff of its file change.

## Training

1. What is `Judgment` responsible for?
2. Which methods does `Judgment` expose?
3. Which project types use `Judgment`?

### Answers

1. How one agent did on one pass, and what should change.
2. `instruction`, `withPublish`, `withLocal`.
3. [AdminController](../../admin/AdminController.md), [GitHubChangePublisher](../../adapter/improvement/GitHubChangePublisher.md), [ImprovementStore](ImprovementStore.md), [ImprovementStoreContract](../../contract/ImprovementStoreContract.md), [ImprovementWorker](../../adapter/improvement/ImprovementWorker.md), [ImprovementWorkflow](ImprovementWorkflow.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md) and 2 more.
