# GitHubChangePublisher

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisher.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisher.java).

## The type

Opens a pull request on GitHub for an allowlisted edit. It never merges. A disabled publisher, a missing token, a path outside the allowlist, or a file over the size cap returns a note and the judgment stays stored. The local branch is a separate step; this publisher only talks to GitHub.

Public surface:

- `GitHubChangePublisher(boolean enabled, String repository, String base, String tokenSecret, SecretSource secrets, GitHubClient client, JsonMapper json)`
- `PublishResult open(String work, Judgment judgment)`
- `static boolean allowed(List<FileEdit> edits)`: A code or configuration path the factory itself may change.

Nested interface `GitHubChangePublisher.GitHubClient`: One GitHub API call.

- `String request(String method, String path, String body, String token)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `GitHubChangePublisher` constructor takes `JsonMapper`.

## Training

1. What is `GitHubChangePublisher` responsible for?
2. Which methods does `GitHubChangePublisher` expose?
3. What does the test `anAllowlistedEditOpensAPullRequest` cover?

### Answers

1. Opens a pull request on GitHub for an allowlisted edit.
2. `open`, `allowed`.
3. `anAllowlistedEditOpensAPullRequest` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java) is the first test of `GitHubChangePublisher`. It exercises the behavior named by that method: an allowlisted edit opens a pull request. Other tests in that file: `anOpenPullRequestForTheSameBranchIsLinked`, `publishingOffAMissingTokenOrAForbiddenPathStoresNothing`, `aPacksAgentMdIsRefusedSoNoModelChangesWhenAPersonIsAsked`, `aPackEditOpensAPullRequestWhenPublishingIsOn`, `aJudgmentWithoutFilesOrABaseBranchToReadOpensNothing`, `aPullRequestGitHubDescribesWithoutAUrlIsNotLinked`, `aFileAlreadyOnTheBranchIsUpdatedFromItsSha`, `onlyFactoryCodeApplicationYamlAndPackPagesUnderTheCapAreAllowed`, `codeThatChecksTheFactorysWorkIsNotOneItMayChange`, `aLongBranchIsCutAndAnOlderRowsShortNoteGetsTheWholeWarning`.
