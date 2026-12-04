# GcsObjectStore

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcsObjectStore.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcsObjectStore.java).

## The type

The `ObjectStore` on Cloud Storage for the run archive: the bucket is named on each call, the object name is the work id and the body is a summary of the completed run and its blackboard. An upload that finds no bucket creates it in the project and uploads again, so a bucket made beforehand needs no permission to create one.

Public surface:

- `GcsObjectStore(GcpHttp http, String project)`
- `void put(String bucket, String key, String body)`
- `Optional<String> get(String bucket, String key)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. StepFailures reads its HttpTimeoutException as a timeout. GcsObjectStore does not import the JDK client. It uses GcpHttp, which holds the HttpClient.

## Training

1. What is `GcsObjectStore` responsible for?
2. Which methods does `GcsObjectStore` expose?
3. Which suite tests `GcsObjectStore`?

### Answers

1. The `ObjectStore` on Cloud Storage for the run archive: the bucket is named on each call, the object name is the work id and the body is a summary of the completed run and its blackboard.
2. `put`, `get`.
3. [backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcsObjectStoreIT.java](../../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcsObjectStoreIT.java) runs the 6 tests of [ObjectStoreContract](../../contract/ObjectStoreContract.md) against `GcsObjectStore`.
