# HttpSend

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/HttpSend.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/HttpSend.java).

## The type

Posts a notice over HTTP and says what the reply means for another attempt: a 2xx was sent; a 429 is retried after its `Retry-After`; 408 and 5xx and a lost connection are retried; 400, 401, 403, 404 and any other 4xx are not, because the payload, credential or address is wrong.

Package-private and protected members:

- `static HttpClient client()`
- `Inbox.Attempt post(URI uri, String contentType, String body, Map<String, String> headers)`
- `Optional<String> postForm(URI uri, String form)`: The body of a 2xx reply, for the token endpoint; empty for any other reply.
- `Inbox.Attempt attempt(int status, Optional<String> retryAfter)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. HttpSend uses `HttpClient` in this file.

## Training

1. What is `HttpSend` responsible for?
2. Which package-private or protected methods does `HttpSend` declare?
3. What does the test `aSendThatTimesOutIsWorthAnotherAttempt` cover?

### Answers

1. Posts a notice over HTTP and says what the reply means for another attempt: a 2xx was sent; a 429 is retried after its `Retry-After`; 408 and 5xx and a lost connection are retried; 400, 401, 403, 404 and any other 4xx are not, because the payload, credential or address is wrong.
2. `client`, `post`, `postForm`, `attempt`.
3. `aSendThatTimesOutIsWorthAnotherAttempt` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/HttpSendTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/HttpSendTest.java) is the first test of `HttpSend`. It exercises the behavior named by that method: a send that times out is worth another attempt. Other tests in that file: `anInterruptedSendStopsAndKeepsTheThreadInterrupted`.
