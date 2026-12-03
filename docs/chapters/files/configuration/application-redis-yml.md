# application-redis.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-redis.yml](../../../../factory-app/src/main/resources/application-redis.yml).

## The file

Short-term memory in Redis or Valkey: each run's process snapshots and the memory contexts are shared by every instance and survive a restart as long as the server keeps its data (run it with --appendonly yes). Long-term memory stays wherever factory.memory.backend puts it, so pair this profile with a database profile, for example --spring.profiles.active=local,jdbc,redis. Boot builds the client from spring.data.redis.\*, and SPRING\_DATA\_REDIS\_HOST, SPRING\_DATA\_REDIS\_PORT and SPRING\_DATA\_REDIS\_PASSWORD override the values below. docs/running-configurations.md shows how to run each combination.

Settings:

- `spring`
- `spring.data`
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).

## Training

1. What is `application-redis.yml` for?
2. Which settings does `application-redis.yml` set?
3. Which tests run with the `redis` profile?

### Answers

1. Short-term memory in Redis or Valkey: each run's process snapshots and the memory contexts are shared by every instance and survive a restart as long as the server keeps its data (run it with --appendonly yes).
2. `spring.data`, `factory.memory`.
3. [BackendBootIT](../suites/BackendBootIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) and [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
