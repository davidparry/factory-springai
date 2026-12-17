# EpisodeRepositoryContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/EpisodeRepositoryContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/EpisodeRepositoryContract.java).

## The type

What every `EpisodeRepository` adapter must do: keep an episode once under its id, the first recording winning; give it back as it was recorded; and answer a query from its own partition, a tenant, factory, project, agent and contract version, whatever repository each run read, newest first and by id among episodes that ended together, up to the query's limit. Each backend's test extends this class and supplies an empty repository through `newRepository`.

Package-private and protected members:

- `protected MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", null)`
- `protected AgentId AGENT = AgentId.READINESS`
- `protected Instant ENDED = Instant.parse("2026-12-01T10:00:00Z")`
- `protected abstract EpisodeRepository newRepository()`: A repository that holds no episodes.

Tests every implementation runs:

- `anEpisodeIsKeptOnceAndTheFirstRecordingWins`: An episode is kept once and the first recording wins.
- `anEpisodeComesBackAsItWasRecorded`: An episode comes back as it was recorded.
- `aQueryReadsOnlyItsOwnPartitionWhateverRepositoryARunRead`: A query reads only its own partition whatever repository a run read.
- `aQueryIsNewestFirstThenByIdAmongEpisodesThatEndedTogetherUpToItsLimit`: A query is newest first then by id among episodes that ended together up to its limit.

Run by [InMemoryEpisodeRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryEpisodeRepositoryTest.java) in `factory-test-contracts`, [DynamoEpisodeRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepositoryIT.java) in `backends/factory-aws`, [CosmosEpisodeRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepositoryIT.java) in `backends/factory-azure`, [JdbcEpisodeRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcEpisodeRepositoryIT.java) in `backends/factory-jdbc`, [MongoEpisodeRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoEpisodeRepositoryIT.java) in `backends/factory-mongodb`, [ObsidianEpisodeRepositoryIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepositoryIT.java) in `backends/factory-obsidian` and [RedisEpisodeRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepositoryIT.java) in `backends/factory-redis`.

The port it proves is [EpisodeRepository](../domain/episodic/EpisodeRepository.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. EpisodeRepositoryContract uses `BeforeEach` in this file.

## Training

1. What is `EpisodeRepositoryContract` responsible for?
2. Which tests does `EpisodeRepositoryContract` run against each implementation?
3. Which test classes run `EpisodeRepositoryContract`?

### Answers

1. What every `EpisodeRepository` adapter must do: keep an episode once under its id, the first recording winning; give it back as it was recorded; and answer a query from its own partition, a tenant, factory, project, agent and contract version, whatever repository each run read, newest first and by id among episodes that ended together, up to the query's limit.
2. `anEpisodeIsKeptOnceAndTheFirstRecordingWins`, `anEpisodeComesBackAsItWasRecorded`, `aQueryReadsOnlyItsOwnPartitionWhateverRepositoryARunRead`, `aQueryIsNewestFirstThenByIdAmongEpisodesThatEndedTogetherUpToItsLimit`.
3. [InMemoryEpisodeRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryEpisodeRepositoryTest.java) in `factory-test-contracts`, [DynamoEpisodeRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoEpisodeRepositoryIT.java) in `backends/factory-aws`, [CosmosEpisodeRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepositoryIT.java) in `backends/factory-azure`, [JdbcEpisodeRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcEpisodeRepositoryIT.java) in `backends/factory-jdbc`, [MongoEpisodeRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoEpisodeRepositoryIT.java) in `backends/factory-mongodb`, [ObsidianEpisodeRepositoryIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepositoryIT.java) in `backends/factory-obsidian` and [RedisEpisodeRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisEpisodeRepositoryIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
