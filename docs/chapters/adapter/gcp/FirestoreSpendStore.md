# FirestoreSpendStore

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStore.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStore.java).

## The type

Spend rows as Firestore documents under `spend`, each with a random id so processes recording at the same millisecond keep both rows. On Google the client uses its own TLS host and the given credentials; an emulator such as Floci serves the same gRPC API in plaintext.

Public surface:

- `static FirestoreSpendStore emulator(String endpoint, String project)`: An emulator's plaintext gRPC endpoint, with Firestore's emulator credentials.
- `static FirestoreSpendStore google(String project, Credentials credentials)`: Google's Firestore over TLS, each call authorized by the credentials.
- `void add(String key, Instant at, long tokens, long costMicros)`
- `List<Entry> since(String key, Instant since)`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Google Cloud Firestore `ApiFuture`.** The Firestore client's asynchronous result. The store waits on it and wraps a failure as an illegal state. FirestoreSpendStore uses `ApiFuture` in this file.
- **Google Cloud Firestore.** Firestore and FirestoreOptions over gRPC. On Google the options take the project and credentials and keep the client's default TLS host. For an emulator, InstantiatingGrpcChannelProvider and FixedCredentialsProvider open a plaintext channel with emulator credentials. The collection is spend. FirestoreSpendStore uses `FixedCredentialsProvider` in this file.
- **Google Auth Library `Credentials`.** Google credentials, which GcpAutoConfiguration looks up only for a service that calls Google. GcpHttp asks them for each call's request metadata, which carries the bearer token, and the Firestore client takes them in its options. With an emulator endpoint none are looked up. `FirestoreSpendStore.google` uses `Credentials`.

## Training

1. What is `FirestoreSpendStore` responsible for?
2. Which methods does `FirestoreSpendStore` expose?
3. What does the test `googleIsFirestoresOwnTlsHostWithTheCredentials` cover?

### Answers

1. Spend rows as Firestore documents under `spend`, each with a random id so processes recording at the same millisecond keep both rows.
2. `emulator`, `google`, `add`, `since`, `close`.
3. `googleIsFirestoresOwnTlsHostWithTheCredentials` in [backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStoreTest.java](../../../../backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStoreTest.java): Builds the Google options and checks the project, the `firestore.googleapis.com` host and the credentials. Other tests in that file: `anEmulatorIsReachedWithEmulatorCredentials`, `anEmulatorEndpointNeedsAHostAndPort`, `aRowWithoutATimeIsSkippedAndAMissingCountIsZero`, `anInterruptedCallKeepsTheInterruptAndAFailedOneSaysSo`, `aClientThatWillNotCloseSaysSo`. [FirestoreSpendStoreIT](../../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/FirestoreSpendStoreIT.java) also runs the 5 tests of [SpendStoreContract](../../contract/SpendStoreContract.md).
