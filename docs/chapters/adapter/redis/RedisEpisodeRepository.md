# RedisEpisodeRepository

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepository.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepository.java).

## The type

Redis episodes. Each partition keeps, under its hash tag, a hash of its episodes by id and a sorted set of their recency keys, all with one score, so the set orders them as text: newest first. One script adds an episode to both unless the hash holds its id already, so recording one again adds nothing, and every key in the set has its episode in the hash.

Public surface:

- `RedisEpisodeRepository(StringRedisTemplate redis, String keyPrefix)`
- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RedisEpisodeRepository uses `DataAccessException` in this file.
- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A board append or hide, a context save or addition, and a proposition save each run as one Lua script, so its checks and writes are one atomic step. The `RedisEpisodeRepository` constructor takes `StringRedisTemplate`.

## Training

1. What is `RedisEpisodeRepository` responsible for?
2. Which methods does `RedisEpisodeRepository` expose?
3. What does the test `aPartitionsKeysShareItsHashTagSoAClusterKeepsThemInOneSlot` cover?

### Answers

1. Redis episodes.
2. `record`, `query`.
3. `aPartitionsKeysShareItsHashTagSoAClusterKeepsThemInOneSlot` in [backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepositoryIT.java](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepositoryIT.java) is the first test of `RedisEpisodeRepository`. It exercises the behavior named by that method: a partitions keys share its hash tag so a cluster keeps them in one slot. [RedisEpisodeRepositoryIT](../../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepositoryIT.java) also runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md).
