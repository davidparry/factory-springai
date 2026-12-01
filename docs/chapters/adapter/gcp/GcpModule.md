# GcpModule

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpModule.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpModule.java).

## The type

The gcp module: messages on Pub/Sub, the archive on Cloud Storage and secrets on Secret Manager as `gcp`, and spend on Firestore as `firestore`.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-gcp/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `GcpModule` responsible for?
2. Which methods does `GcpModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The gcp module: messages on Pub/Sub, the archive on Cloud Storage and secrets on Secret Manager as `gcp`, and spend on Firestore as `firestore`.
2. `name`, `backends`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpModuleTest.java](../../../../backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpModuleTest.java) is the first test of `GcpModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `gcpServesMessagesArchiveAndSecretsAndFirestoreServesSpend`.
