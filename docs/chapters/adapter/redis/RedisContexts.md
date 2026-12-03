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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. RedisContexts implements `ContextRepository`.

## Training

1. What is `RedisContexts` responsible for?
2. Which methods does `RedisContexts` expose?
3. What does the test `aFactoryContextWhoseSaveRedisDoesNotConfirmIsAConflict` cover?

### Answers

1. Redis contexts: each context is one hash under its hash tag, holding its version and its objects as one JSON array.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. `aFactoryContextWhoseSaveRedisDoesNotConfirmIsAConflict` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextsTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisContextsTest.java) is the first test of `RedisContexts`. It exercises the behavior named by that method: a factory context whose save redis does not confirm is a conflict. Other tests in that file: `anotherContextIsSavedAtVersionOneWhenRedisDoesNotSayWhichVersion`, `aContextMissingItsVersionOrItsObjectsIsNotFound`.
