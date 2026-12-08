# RepositoryUrls

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/RepositoryUrls.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/RepositoryUrls.java).

## The type

Public https repository URLs in the shape `factory-git-mcp` checks out: `https` with a host, an owner and a name, and no user, query or fragment. SSH and plain http are not repositories this factory can check out. A host whose first label is `api` is an endpoint in the story, not a repository.

Public surface:

- `static List<Found> find(String text)`: The URLs in `text`, in the order they appear, with a repeated URL kept once.
- `static List<Found> in(BoardView board)`: The repositories to check out.

Nested record `RepositoryUrls.Found`: One URL the git server can check out, and the repository name used as its directory.

- `Found(String url, String name)`

## Training

1. What is `RepositoryUrls` responsible for?
2. Which methods does `RepositoryUrls` expose?
3. What does the test `aPublicHttpsUrlIsKeptOnceAndAGitSuffixIsTheSameRepository` cover?

### Answers

1. Public https repository URLs in the shape `factory-git-mcp` checks out: `https` with a host, an owner and a name, and no user, query or fragment.
2. `find`, `in`.
3. `aPublicHttpsUrlIsKeptOnceAndAGitSuffixIsTheSameRepository` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/RepositoryUrlsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/RepositoryUrlsTest.java) is the first test of `RepositoryUrls`. It exercises the behavior named by that method: a public https url is kept once and a git suffix is the same repository. Other tests in that file: `sshHttpCredentialsQueriesAndBrokenHostsAreNotRepositories`, `anAnswerCanNameARepositoryTheRequirementsLeftOut`, `anApiUrlInTheStoryIsNotARepositoryAndAnAnswerNamesTheCheckout`, `onlyTheLatestAnswerIsSearchedForAGitUrl`, `aRepositoryWrittenInTheRequirementsIsFoundWhenNoAnswerNamesOne`, `aTokenThatIsNotAUriIsPassedOver`, `anAddressLiteralIsNotAHostTheFactoryChecksOut`, `anEmptyBoardNamesNoRepository`.
