# RedisContexts

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisContexts.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisContexts.java).

## The type

Redis contexts: each context is one hash under its hash tag, holding its version and its objects as one JSON array. A factory context is saved by a script only while the stored version is still the one it was read at; any other context is saved over whatever is stored.

Public surface:

- `RedisContexts(StringRedisTemplate redis, String keyPrefix, ContextCodec codec)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A snapshot save, a context save and a context's propositions each run as one Lua script, so the version check and the writes are one atomic step. The `RedisContexts` constructor takes `StringRedisTemplate`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `RedisContexts`: `Context` in `create`, `createWithId`, `save`, `findById` and `delete`; `ContextRepository`, which `RedisContexts` implements.

## Training

1. What is `RedisContexts` responsible for?
2. Which methods does `RedisContexts` expose?
3. What does the test `aFactoryContextWhoseSaveRedisDoesNotConfirmIsAConflict` cover?
4. Which Embabel pieces does `RedisContexts` use, and where?

### Answers

1. Redis contexts: each context is one hash under its hash tag, holding its version and its objects as one JSON array.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. `aFactoryContextWhoseSaveRedisDoesNotConfirmIsAConflict` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextsTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextsTest.java) is the first test of `RedisContexts`. It exercises the behavior named by that method: a factory context whose save redis does not confirm is a conflict. Other tests in that file: `anotherContextIsSavedAtVersionOneWhenRedisDoesNotSayWhichVersion`, `aContextMissingItsVersionOrItsObjectsIsNotFound`.
4. Embabel contexts: `Context` in `create`, `createWithId`, `save`, `findById` and `delete`; `ContextRepository`, which `RedisContexts` implements.
