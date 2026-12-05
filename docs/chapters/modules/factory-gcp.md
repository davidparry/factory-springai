# factory-gcp

Maven module `com.davidparry:factory-gcp`, packaged as a jar. Source: [backends/factory-gcp/pom.xml](../../../backends/factory-gcp/pom.xml).

## The module

Pub/Sub intake and notices, the GCS archive, Secret Manager and the Firestore spend ledger.

The HTTP adapters use the JDK client, with an Application Default Credentials token on Google and none on an emulator. Firestore is gRPC, so that one adapter uses the Firestore client.

Parent: [factory-backends](factory-backends.md).

Project modules it uses: [factory-core](factory-core.md) (test-jar, test).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `com.google.cloud:google-cloud-firestore`, `com.google.auth:google-auth-library-oauth2-http`, `org.testcontainers:testcontainers-junit-jupiter` (test) and `io.floci:testcontainers-floci-gcp` (test).

Packages:

- [`com.davidparry.factory.adapter.gcp`](../adapter/gcp/FirestoreSpendStore.md), in Adapter: GCP: 9 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-gcp/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [GcpModule](../adapter/gcp/GcpModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-gcp/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [GcpAutoConfiguration](../adapter/gcp/GcpAutoConfiguration.md), an auto-configuration.

Test sources: 9 files under `src/test/java` and 8 under `src/integration/java`.

## Training

1. What does the `factory-gcp` module hold?
2. Which project modules does `factory-gcp` use?
3. How does `factory-gcp` register its classes?

### Answers

1. Pub/Sub intake and notices, the GCS archive, Secret Manager and the Firestore spend ledger.
2. `factory-core` (test-jar, test) and `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `GcpModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `GcpAutoConfiguration`.
