# SessionRepositories

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/SessionRepositories.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/SessionRepositories.java).

## The type

Checks the repositories named on a board out under that work's session folder, before the catalog agent runs. Empty when there is nothing to check out or every checkout succeeded. A value is the clarification to ask because a repository could not be read, or the catalog file no longer matches the recorded one.

Public surface:

- `Optional<String> prepare(BoardView board)`
- `default List<RepositoryUrls.Found> projects(BoardView board)`: The projects mapped to the work's client id; none without a client server.
- `default List<String> criteria(BoardView board)`: Acceptance-criterion lines read from a checkout's catalog file.
- `default void remember(BoardView board)`: Pins the catalog file's content hash, branch, version and commit.
- `SessionRepositories NONE = board -> Optional.empty()`: No git server is configured, so a pass does not check a repository out.

Implemented by [CheckoutSessions](../../adapter/agent/CheckoutSessions.md).

## Training

1. What is `SessionRepositories` responsible for?
2. Which methods does `SessionRepositories` expose?
3. What does the test `withoutAGitServerNothingIsCheckedOutAndNoClientProjectIsMapped` cover?

### Answers

1. Checks the repositories named on a board out under that work's session folder, before the catalog agent runs.
2. `prepare`, `projects`, `criteria`, `remember`.
3. `withoutAGitServerNothingIsCheckedOutAndNoClientProjectIsMapped` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/SessionRepositoriesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/SessionRepositoriesTest.java) is the first test of `SessionRepositories`. It exercises the behavior named by that method: without a git server nothing is checked out and no client project is mapped. Other tests in that file: `aCheckoutThatReadsTheClientServerAnswersWithItsProjects`.
