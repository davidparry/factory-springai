# factory-redis

Maven module `com.davidparry:factory-redis`, packaged as a jar. Source: [backends/factory-redis/pom.xml](../../../backends/factory-redis/pom.xml).

## The module

Redis board, context and long-term memory, context locks and token spend.

The adapters build on Spring Boot's Redis auto-configuration, so spring.data.redis.\* and service connections work as usual. RedisModule owns that auto-configuration: it is left out unless some part selects redis. Spring Integration is here only for its RedisLockRegistry.

Parent: [factory-backends](factory-backends.md).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `org.springframework.boot:spring-boot-data-redis`, `org.springframework.integration:spring-integration-redis` and `org.testcontainers:testcontainers-junit-jupiter` (test).

Packages:

- [`com.davidparry.factory.adapter.redis`](../adapter/redis/RedisBackendProperties.md), in Adapter: Redis: 12 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-redis/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [RedisModule](../adapter/redis/RedisModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-redis/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [RedisMemoryAutoConfiguration](../adapter/redis/RedisMemoryAutoConfiguration.md), an auto-configuration.

Test sources: 8 files under `src/test/java` and 11 under `src/integration/java`.

## Training

1. What does the `factory-redis` module hold?
2. Which project modules does `factory-redis` use?
3. How does `factory-redis` register its classes?

### Answers

1. Redis board, context and long-term memory, context locks and token spend.
2. `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `RedisModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `RedisMemoryAutoConfiguration`.
