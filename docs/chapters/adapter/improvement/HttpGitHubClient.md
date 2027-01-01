# HttpGitHubClient

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/HttpGitHubClient.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/HttpGitHubClient.java).

## The type

The GitHub REST API over `HttpClient`. A non-2xx response comes back as an empty body so a missing file can be created, and a failure to open the pull request is reported by an empty URL.

Public surface:

- `HttpGitHubClient()`
- `String request(String method, String path, String body, String token)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. HttpGitHubClient uses `HttpClient` in this file.

## Training

1. What is `HttpGitHubClient` responsible for?
2. Which methods does `HttpGitHubClient` expose?
3. What does the test `theDefaultClientTalksToGitHub` cover?

### Answers

1. The GitHub REST API over `HttpClient`.
2. `request`.
3. `theDefaultClientTalksToGitHub` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/HttpGitHubClientTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/HttpGitHubClientTest.java) is the first test of `HttpGitHubClient`. It exercises the behavior named by that method: the default client talks to git hub. Other tests in that file: `aReadCarriesTheTokenAndTheApiVersion`, `aWriteSendsItsBodyAsJson`, `aMissingFileOrAnUnreachableApiReadsAsAnEmptyBody`, `anInterruptedCallReadsAsAnEmptyBodyAndKeepsTheInterrupt`.
