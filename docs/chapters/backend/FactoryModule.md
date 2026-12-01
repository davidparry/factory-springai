# FactoryModule

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/FactoryModule.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/FactoryModule.java).

## The type

What one packaged module provides. A module lists its implementation in `META-INF/services/com.davidparry.factory.backend.FactoryModule`; the startup check, the auto-configuration filter and `/actuator/info` read every listed module. Implementations need a public no-argument constructor.

Public surface:

- `String name()`: The module's short name, such as `jdbc`: the one `-Dwith-<name>` includes.
- `Set<String> backends(BackendComponent component)`: The backends this module provides for `component`; empty when it provides none.
- `default Set<String> autoConfigurations()`: Spring Boot auto-configuration this module's technology brings, as class names or package prefixes ending in `.`.

Implemented by [AwsModule](../adapter/aws/AwsModule.md), [AzureModule](../adapter/azure/AzureModule.md), [CoreModule](CoreModule.md), [GcpModule](../adapter/gcp/GcpModule.md), [JdbcModule](../adapter/jdbc/JdbcModule.md), [KafkaModule](../adapter/kafka/KafkaModule.md), [ModelJarsModule](../adapter/modeljars/ModelJarsModule.md), [MongoModule](../adapter/mongodb/MongoModule.md), [ObsidianModule](../adapter/obsidian/ObsidianModule.md) and [RedisModule](../adapter/redis/RedisModule.md).

## Training

1. What is `FactoryModule` responsible for?
2. Which methods does `FactoryModule` expose?
3. Which classes implement `FactoryModule`?

### Answers

1. What one packaged module provides.
2. `name`, `backends`, `autoConfigurations`.
3. `AwsModule`, `AzureModule`, `CoreModule`, `GcpModule`, `JdbcModule`, `KafkaModule`, `ModelJarsModule`, `MongoModule`, `ObsidianModule`, `RedisModule`.
