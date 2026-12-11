# GitWorkspace

Package `com.davidparry.factory.gitmcp`. Source: [factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitWorkspace.java](../../../factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitWorkspace.java).

## The type

Checks a public https repository out under a workspace directory and can change files there. Commit runs only after `ssh` in batch mode can already log in to that host. The server never stores a password and never pushes.

Public surface:

- `GitWorkspace(Path root, Commands commands, Pages pages)`
- `static GitWorkspace local(String envRoot, String home)`: The workspace for this process.
- `Path root()`: The directory checkouts live under.
- `String cloneRepository(String url)`: Checks `url` out, or reuses the checkout when it is already that remote.
- `String cloneRepository(String url, String session)`: Checks `url` out under `session` when that is one path segment, or under the owner and name when `session` is blank.
- `String status(String url)`: The branch and porcelain status of the checkout for `url`.
- `String status(String url, String session)`: The branch and porcelain status of the checkout for `url` under `session`.
- `String writeFile(String url, String path, String contents)`: Writes `contents` at `path` inside the checkout.
- `String writeFile(String url, String session, String path, String contents)`: Writes `contents` at `path` inside the checkout under `session`.
- `String commit(String url, String message)`: Commits the checkout when batch-mode SSH to its host already succeeds.
- `String commit(String url, String session, String message)`: Commits the checkout under `session`.

Nested record `GitWorkspace.Repository`: One public https repository: its URL, host, owner, and name.

- `Repository(String url, String host, String owner, String name)`

Nested record `GitWorkspace.CommandResult`: The text and exit code of one local command.

- `CommandResult(int exit, String out, String err)`
- `String text()`: Standard output and standard error, in that order.

Nested interface `GitWorkspace.Commands`: Runs a local command.

- `CommandResult run(List<String> command, boolean anonymous)`

Nested interface `GitWorkspace.Pages`: Reads the body of one URL.

- `String body(URI uri)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. GitWorkspace uses `Logger` in this file.

## Training

1. What is `GitWorkspace` responsible for?
2. Which methods does `GitWorkspace` expose?
3. What does the test `aMissingUrlIsRefused` cover?

### Answers

1. Checks a public https repository out under a workspace directory and can change files there.
2. `local`, `root`, `cloneRepository`, `status`, `writeFile`, `commit`.
3. `aMissingUrlIsRefused` in [factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitWorkspaceTest.java](../../../factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitWorkspaceTest.java) is the first test of `GitWorkspace`. It exercises the behavior named by that method: a missing url is refused. Other tests in that file: `sshHttpAndLocalUrlsAreRefused`, `aPrivateGitHubPayloadIsRefusedBeforeGitRuns`, `aPublicRepositoryIsClonedAnonymouslyAndAPathOutsideTheCheckoutIsRefused`, `aSessionIdChecksTheRepositoryOutUnderThatFolderAndReusesIt`, `aHostThatIsNotGitHubSkipsTheGitHubPayload`, `commitIsRefusedWhenSshLoginFails`, `commitRunsWhenSshLoginSucceedsAndTheCommandLineHasNoPassword`, `commitIsRefusedWhenGitHasNoAuthor`, `aFailedCloneRemovesThePartialCheckout`, `commitAndStatusRefuseACheckoutThatIsNotReady`, `aUrlWithoutAnOwnerAndANameIsRefused`, `aReadThatNeedsALoginAndABrokenCheckoutAreRefused`, `aCheckoutThatBelongsToAnotherRepositoryIsRefused`, `aBlankWorkspaceRootUsesTheHomeDirectory`, `aUrlWithAQueryAFragmentOrNoHostIsRefused`, `aCheckoutDirectoryThatCannotBeCreatedIsRefused`, `aFailedCloneLeavesAnExistingFileInPlace`, `aFailedCloneWithNothingWrittenHasNothingToRemove`, `aFileThatCannotBeWrittenIsRefused`, `aNullPathAndANullCommitMessageAreRefused`, `theSingleArgumentCallsUseNoSession`, `aFailedCloneThatCannotBeRemovedIsRefused`, `aFailedCloneWhoseDirectoryCannotBeListedIsRefused`, `commitAcceptsAnSshLoginThatExitsZero`.
