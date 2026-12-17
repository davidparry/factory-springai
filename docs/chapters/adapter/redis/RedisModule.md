# RedisModule

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisModule.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisModule.java).

## The type

The redis module: every memory part, episodes, context locks and token spend, through Boot's Redis client.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`
- `Set<String> autoConfigurations()`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-redis/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `RedisModule` responsible for?
2. Which methods does `RedisModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The redis module: every memory part, episodes, context locks and token spend, through Boot's Redis client.
2. `name`, `backends`, `autoConfigurations`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisModuleTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisModuleTest.java) is the first test of `RedisModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `itServesEveryMemoryPartAndSpendButNoMessaging`, `bootsRedisClientIsLeftOutUntilAComponentUsesRedis`.
