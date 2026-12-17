# factory-azure

Maven module `com.davidparry:factory-azure`, packaged as a jar. Source: [backends/factory-azure/pom.xml](../../../backends/factory-azure/pom.xml).

## The module

Cosmos DB board, context and long-term memory and context locks.

The adapters use the azure-cosmos SDK directly, in gateway mode. The endpoint and key come from the environment, never from YAML. Tests run on Floci's Azure emulator, which serves Cosmos DB's SQL API natively on Linux and ARM, with transactional batch and patch.

Parent: [factory-backends](factory-backends.md).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `com.azure:azure-cosmos`, `com.fasterxml.jackson.core:jackson-databind`, `org.testcontainers:testcontainers-junit-jupiter` (test) and `io.floci:testcontainers-floci-az` (test).

Packages:

- [`com.davidparry.factory.adapter.azure`](../adapter/azure/AzureModule.md), in Adapter: Azure: 10 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-azure/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [AzureModule](../adapter/azure/AzureModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-azure/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [CosmosMemoryAutoConfiguration](../adapter/azure/CosmosMemoryAutoConfiguration.md), an auto-configuration.

Test sources: 11 files under `src/test/java` and 10 under `src/integration/java`.

Plugins:

- `maven-surefire-plugin`: An account in the unit tests' environment, so reading it from there is tested; never contacted.

## Training

1. What does the `factory-azure` module hold?
2. Which project modules does `factory-azure` use?
3. How does `factory-azure` register its classes?

### Answers

1. Cosmos DB board, context and long-term memory and context locks.
2. `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `AzureModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `CosmosMemoryAutoConfiguration`.
