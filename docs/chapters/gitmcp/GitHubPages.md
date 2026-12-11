# GitHubPages

Package `com.davidparry.factory.gitmcp`. Source: [factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitHubPages.java](../../../factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitHubPages.java).

## The type

Reads whether a GitHub repository is public. The body is the JSON GitHub returns for that repository. A missing `private` field, or `private: true`, is not public.

Public surface:

- `static boolean isPublic(String body)`: Whether `body` is a public repository's JSON.
- `static GitWorkspace.Pages network()`: A page reader that calls GitHub's public API.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. GitHubPages uses `HttpClient` in this file.

## Training

1. What is `GitHubPages` responsible for?
2. Which methods does `GitHubPages` expose?
3. What does the test `aPrivatePayloadIsNotPublicAndAPublicOneIs` cover?

### Answers

1. Reads whether a GitHub repository is public.
2. `isPublic`, `network`.
3. `aPrivatePayloadIsNotPublicAndAPublicOneIs` in [factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitHubPagesTest.java](../../../factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitHubPagesTest.java) is the first test of `GitHubPages`. It exercises the behavior named by that method: a private payload is not public and a public one is. Other tests in that file: `theNetworkReaderKeepsAPublicBodyAndRefusesAnythingElse`, `anInterruptedReadRefusesTheRepository`.
