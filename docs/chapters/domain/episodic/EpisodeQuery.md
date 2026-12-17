# EpisodeQuery

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeQuery.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeQuery.java).

## The type

Which episodes to read: one partition, the episodes of `agent` under `contractVersion` in `scope`'s tenant, factory and project, whatever repository each run read; at most `limit` of them, newest first. Episodes of another project are never reused.

Public surface:

- `EpisodeQuery(MemoryScope scope, AgentId agent, int contractVersion, int limit)`
- `boolean matches(Episode episode)`: Whether `episode` is in the query's partition.

## Training

1. What is `EpisodeQuery` responsible for?
2. Which methods does `EpisodeQuery` expose?
3. Which project types use `EpisodeQuery`?

### Answers

1. Which episodes to read: one partition, the episodes of `agent` under `contractVersion` in `scope`'s tenant, factory and project, whatever repository each run read; at most `limit` of them, newest first.
2. `matches`.
3. [CosmosEpisodeRepository](../../adapter/azure/CosmosEpisodeRepository.md), [DynamoEpisodeRepository](../../adapter/aws/DynamoEpisodeRepository.md), [EpisodeCandidates](EpisodeCandidates.md), [EpisodeRepository](EpisodeRepository.md), [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md), [InMemoryEpisodeRepository](../../adapter/memory/InMemoryEpisodeRepository.md), [JdbcEpisodeRepository](../../adapter/jdbc/JdbcEpisodeRepository.md), [MemoryDocuments](../../adapter/memory/MemoryDocuments.md) and 4 more.
