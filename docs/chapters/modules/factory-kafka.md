# factory-kafka

Maven module `com.davidparry:factory-kafka`, packaged as a jar. Source: [backends/factory-kafka/pom.xml](../../../backends/factory-kafka/pom.xml).

## The module

Kafka run intake, run notices and board events.

The adapters build on Spring Boot's Kafka auto-configuration, so spring.kafka.\* and service connections work as usual. KafkaModule owns that auto-configuration: it is left out unless messages or board events select kafka.

Parent: [factory-backends](factory-backends.md).

Project modules it uses: [factory-core](factory-core.md) (test-jar, test).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `org.springframework.boot:spring-boot-kafka`, `org.testcontainers:testcontainers-junit-jupiter` (test) and `org.testcontainers:testcontainers-kafka` (test).

Packages:

- [`com.davidparry.factory.adapter.kafka`](../adapter/kafka/KafkaBackendProperties.md), in Adapter: Kafka: 7 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-kafka/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [KafkaModule](../adapter/kafka/KafkaModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-kafka/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [KafkaMessagingAutoConfiguration](../adapter/kafka/KafkaMessagingAutoConfiguration.md), an auto-configuration.

Files:

- [`src/integration/resources/logback-test.xml`](../../../backends/factory-kafka/src/integration/resources/logback-test.xml): Logging for the Kafka module's integration tests, which Logback finds on the test classpath: Spring Boot's console appender at INFO, with the Kafka clients held to warnings.

Test sources: 5 files under `src/test/java` and 5 under `src/integration/java`.

## Training

1. What does the `factory-kafka` module hold?
2. Which project modules does `factory-kafka` use?
3. How does `factory-kafka` register its classes?

### Answers

1. Kafka run intake, run notices and board events.
2. `factory-core` (test-jar, test) and `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `KafkaModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `KafkaMessagingAutoConfiguration`.
