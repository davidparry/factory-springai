# RedisPropositionRepository

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPropositionRepository.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPropositionRepository.java).

## The type

Redis propositions: each id is a GUID and a shared index maps each id to its context. Each context keeps, under its hash tag, a hash of its propositions, their subjects, the active one per subject and when each was last accessed. A save checks and moves the active marker in the same script that writes the proposition, so a context never holds two active propositions about one subject. Only the context is narrowed in Redis; the rest of a query stays in `PropositionQuery.select`.

Public surface:

- `RedisPropositionRepository(StringRedisTemplate redis, String keyPrefix)`
- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisPropositionRepository uses `DataAccessException` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. The `RedisPropositionRepository` constructor takes `StringRedisTemplate`.

## Training

1. What is `RedisPropositionRepository` responsible for?
2. Which methods does `RedisPropositionRepository` expose?
3. What does the test `aPropositionStaysInTheContextItWasSavedIn` cover?

### Answers

1. Redis propositions: each id is a GUID and a shared index maps each id to its context.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `aPropositionStaysInTheContextItWasSavedIn` in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java) is the first test of `RedisPropositionRepository`. It exercises the behavior named by that method: a proposition stays in the context it was saved in. Other tests in that file: `noIdFindsNothing`, `anIdIndexedByASaveThatDiedBeforeWritingIsNeitherFoundNorUpdated`, `aPropositionWhoseAccessTimesWereEvictedReadsAsLastAccessedWhenSaved`. [RedisPropositionRepositoryIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java) also runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).
