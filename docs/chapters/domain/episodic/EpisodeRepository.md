# EpisodeRepository

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeRepository.java).

## The type

Where episodes are kept, chosen by `factory.memory.episodes.backend`. Every adapter runs `EpisodeRepositoryContract`.

Public surface:

- `boolean record(Episode episode)`: Keeps `episode` unless one with its `Episode.id()` is kept already, which stays as it was, so a memory job done twice records each episode once.
- `List<Episode> query(EpisodeQuery query)`: The query's partition, at most its limit, in `Episode.NEWEST_FIRST` order.

Implemented by [CosmosEpisodeRepository](../../adapter/azure/CosmosEpisodeRepository.md), [DynamoEpisodeRepository](../../adapter/aws/DynamoEpisodeRepository.md), [InMemoryEpisodeRepository](../../adapter/memory/InMemoryEpisodeRepository.md), [JdbcEpisodeRepository](../../adapter/jdbc/JdbcEpisodeRepository.md), [MongoEpisodeRepository](../../adapter/mongodb/MongoEpisodeRepository.md), [ObsidianEpisodeRepository](../../adapter/obsidian/ObsidianEpisodeRepository.md) and [RedisEpisodeRepository](../../adapter/redis/RedisEpisodeRepository.md).

The shared test suite for implementations is [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md).

## Training

1. What is `EpisodeRepository` responsible for?
2. Which methods does `EpisodeRepository` expose?
3. Which classes implement `EpisodeRepository`?

### Answers

1. Where episodes are kept, chosen by `factory.memory.episodes.backend`.
2. `record`, `query`.
3. `CosmosEpisodeRepository`, `DynamoEpisodeRepository`, `InMemoryEpisodeRepository`, `JdbcEpisodeRepository`, `MongoEpisodeRepository`, `ObsidianEpisodeRepository`, `RedisEpisodeRepository`.
