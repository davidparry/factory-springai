# GcpSecretReader

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpSecretReader.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpSecretReader.java).

## The type

The `SecretReader` on Secret Manager: reads the latest version of the named secret in the project. A missing secret is reported as absent, so the caller fails the same way it does for a missing environment variable. The application only reads secrets: a deployment stores each one beforehand.

Public surface:

- `GcpSecretReader(GcpHttp http, String project)`
- `String read(String name)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. GcpSecretReader does not import the JDK client. It uses GcpHttp, which holds the HttpClient.

## Training

1. What is `GcpSecretReader` responsible for?
2. Which methods does `GcpSecretReader` expose?
3. Which suite tests `GcpSecretReader`?

### Answers

1. The `SecretReader` on Secret Manager: reads the latest version of the named secret in the project.
2. `read`.
3. [backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcpSecretReaderIT.java](../../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/GcpSecretReaderIT.java) runs the 2 tests of [SecretReaderContract](../../contract/SecretReaderContract.md) against `GcpSecretReader`.
