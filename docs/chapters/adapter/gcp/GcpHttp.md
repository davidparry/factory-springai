# GcpHttp

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpHttp.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpHttp.java).

## The type

One GCP REST API: an emulator, which serves every service on one endpoint without authentication, or one of Google's own, where each call carries the credentials' authorization. Callers send the service's path.

Public surface:

- `URI PUBSUB = URI.create("https://pubsub.googleapis.com")`
- `URI STORAGE = URI.create("https://storage.googleapis.com")`
- `URI SECRET_MANAGER = URI.create("https://secretmanager.googleapis.com")`
- `static GcpHttp emulator(String endpoint)`: Every service on one emulator endpoint, unauthenticated.
- `static GcpHttp google(URI service, Credentials credentials)`: One of Google's services, each call authorized by the credentials.
- `GcpResponse call(String method, String path, String body)`: Sends `body` as JSON, or no body when it is null, and returns the answer whatever its status.
- `GcpResponse media(String method, String path, String body)`: Sends `body` as raw `text/plain`, for a store that keeps the bytes as sent.
- `void callOk(String method, String path, String body)`: Fails on any answer outside 2xx except 409, already there, which counts as done, since every create here is safe to repeat.

Nested record `GcpHttp.GcpResponse`: One answer: its status and its body, empty when there is none.

- `GcpResponse(int status, String body)`
- `boolean ok()`: Whether the call succeeded, with a 2xx status.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. GcpHttp uses `HttpClient` in this file.
- **Google Auth Library `Credentials`.** Google credentials, which GcpAutoConfiguration looks up only for a service that calls Google. GcpHttp asks them for each call's request metadata, which carries the bearer token, and the Firestore client takes them in its options. With an emulator endpoint none are looked up. `GcpHttp.google` uses `Credentials`.

## Training

1. What is `GcpHttp` responsible for?
2. Which methods does `GcpHttp` expose?
3. What does the test `aGoogleCallCarriesTheCredentialsBearerToken` cover?

### Answers

1. One GCP REST API: an emulator, which serves every service on one endpoint without authentication, or one of Google's own, where each call carries the credentials' authorization.
2. `emulator`, `google`, `call`, `media`, `callOk`.
3. `aGoogleCallCarriesTheCredentialsBearerToken` in [backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpHttpTest.java](../../../../backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpHttpTest.java): Sends a call to a local stub server in Google mode and checks the `Authorization: Bearer` header; `anEmulatorCallCarriesNoAuthorization` checks that emulator mode sends none. Other tests in that file: `anEmulatorCallCarriesNoAuthorization`, `googleHasAHostForEachService`, `credentialsThatCannotAuthorizeFailTheCallBeforeItIsSent`, `aTrailingSlashOnTheEndpointIsDropped`, `aBlankEndpointIsRefused`, `eachBodyIsSentWithItsContentType`, `callOkTakesAlreadyThereAsDoneAndRefusesAnyOtherFailure`, `onlyA2xxStatusIsOk`, `anAnswerWithNoBodyHasAnEmptyOne`, `anAnswerSlowerThanTheRequestTimeoutTimesOut`, `aRefusedConnectionFails`, `anInterruptedCallGivesUpAndKeepsTheInterrupt`.
