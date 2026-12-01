# LocalChanges

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/LocalChanges.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/LocalChanges.java).

## The type

Puts an accepted file edit on a local git branch and always returns a diff. A missing remote pull request does not skip this.

Public surface:

- `Prepared prepare(String work, String agent, List<FileEdit> edits)`: Commits `edits` on an `improve/` branch for `work` and `agent`.
- `String preview(List<FileEdit> edits)`: A unified diff of `edits` against the files in the repository.
- `static LocalChanges none()`: Does nothing and returns no diff.

Nested record `LocalChanges.Prepared`: The branch name, the unified diff, and a note when the branch was not created.

- `Prepared(String branch, String diff, String note)`
- `static Prepared none()`

Implemented by [LocalChangeBranch](LocalChangeBranch.md).

## Training

1. What is `LocalChanges` responsible for?
2. Which methods does `LocalChanges` expose?
3. Which classes implement `LocalChanges`?

### Answers

1. Puts an accepted file edit on a local git branch and always returns a diff.
2. `prepare`, `preview`, `none`.
3. `LocalChangeBranch`.
