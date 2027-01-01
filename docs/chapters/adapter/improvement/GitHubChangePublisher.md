# GitHubChangePublisher

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisher.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisher.java).

## The type

Opens a pull request on GitHub for an allowlisted edit. It never merges. A disabled publisher, a missing token, a path outside the allowlist, or a file over the size cap returns a note and the judgment stays stored. The local branch is a separate step; this publisher only talks to GitHub.

Public surface:

- `String PACK_ROOT = "factory-core/src/main/resources/"`
- `GitHubChangePublisher(boolean enabled, String repository, String base, String tokenSecret, SecretSource secrets, GitHubClient client, JsonMapper json)`
- `PublishResult open(String work, Judgment judgment)`
- `static boolean allowed(Judgment judgment)`: A code or configuration path the factory itself may change.
- `static boolean allowed(String agent, ChangeKind kind, List<FileEdit> edits, Set<String> packPaths)`: Checks kind and exact pack ownership as well as the shared repository sandbox.
- `static boolean allowed(List<FileEdit> edits)`: Structural check also used for previews; publication must check the judgment above.
- `static boolean reviewerPack(String path)`: Packs that judge the factory's work.

Nested interface `GitHubChangePublisher.GitHubClient`: One GitHub API call.

- `String request(String method, String path, String body, String token)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. GitHubChangePublisher uses `DefaultResourceLoader` in this file.
- **SnakeYAML.** Parses YAML into maps and lists: an agent pack's front matter and the model profile seeds. YamlBinding then binds the maps to records. GitHubChangePublisher uses `Yaml` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `GitHubChangePublisher` constructor takes `JsonMapper`.

## Training

1. What is `GitHubChangePublisher` responsible for?
2. Which methods does `GitHubChangePublisher` expose?
3. What does the test `anAllowlistedEditOpensAPullRequest` cover?

### Answers

1. Opens a pull request on GitHub for an allowlisted edit.
2. `open`, `allowed`, `reviewerPack`.
3. `anAllowlistedEditOpensAPullRequest` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java) is the first test of `GitHubChangePublisher`. It exercises the behavior named by that method: an allowlisted edit opens a pull request. Other tests in that file: `anOpenPullRequestForTheSameBranchIsLinked`, `publishingOffAMissingTokenOrAForbiddenPathStoresNothing`, `aPacksAgentMdIsRefusedSoNoModelChangesWhenAPersonIsAsked`, `aPackEditOpensAPullRequestWhenPublishingIsOn`, `aPackFileMissingFromTheRemoteBaseNeverCreatesABranchOrPullRequest`, `wrongTreeWrongOwnerAndInventedPackFilesNeverReachGitHub`, `aJudgmentWithoutFilesOrABaseBranchToReadOpensNothing`, `aPullRequestGitHubDescribesWithoutAUrlIsNotLinked`, `aFileAlreadyOnTheBranchIsUpdatedFromItsSha`, `onlyFactoryCodeApplicationYamlAndPackPagesUnderTheCapAreAllowed`, `aPackDirectoryOrABlankShaIsMissingAndANewFileIsPutWithoutASha`, `codeThatChecksTheFactorysWorkIsNotOneItMayChange`, `aConfigurationEditKeepsTheProtectedKeys`, `aConfigurationEditOpensAPullRequestOnlyWhenTheRemoteKeepsTheProtectedKeys`, `aLongBranchIsCutAndAnOlderRowsShortNoteGetsTheWholeWarning`.
