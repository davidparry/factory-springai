# factory-mongodb

Maven module `com.davidparry:factory-mongodb`, packaged as a jar. Source: [backends/factory-mongodb/pom.xml](../../../backends/factory-mongodb/pom.xml).

## The module

MongoDB board, context and long-term memory and context locks.

The adapters build on Spring Boot's MongoDB auto-configuration, so spring.mongodb.\* and service connections work as usual. MongoModule owns that auto-configuration: it is left out unless some part selects mongodb. Writes run in transactions, which need a replica set.

Parent: [factory-backends](factory-backends.md).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `org.springframework.boot:spring-boot-data-mongodb`, `org.mongodb:mongodb-driver-sync`, `org.testcontainers:testcontainers-junit-jupiter` (test) and `org.testcontainers:testcontainers-mongodb` (test).

Packages:

- [`com.davidparry.factory.adapter.mongodb`](../adapter/mongodb/MongoBackendProperties.md), in Adapter: MongoDB: 9 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-mongodb/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [MongoModule](../adapter/mongodb/MongoModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-mongodb/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [MongoMemoryAutoConfiguration](../adapter/mongodb/MongoMemoryAutoConfiguration.md), an auto-configuration.

Test sources: 3 files under `src/test/java` and 11 under `src/integration/java`.

## Training

1. What does the `factory-mongodb` module hold?
2. Which project modules does `factory-mongodb` use?
3. How does `factory-mongodb` register its classes?

### Answers

1. MongoDB board, context and long-term memory and context locks.
2. `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `MongoModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `MongoMemoryAutoConfiguration`.
