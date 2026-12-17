# CosmosEpisodeRepository

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepository.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepository.java).

## The type

Cosmos DB episodes, partitioned by what one query reads and named by the episode's id, so recording one again creates nothing. A query reads one partition in recency key order: newest first.

Public surface:

- `CosmosEpisodeRepository(CosmosMemoryContainers containers)`
- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient, CosmosContainer, CosmosBatch, and CosmosPatchOperations in gateway mode. Writes that must land together, such as a board append or hide, a context addition or a proposition update, go as one transactional batch in one partition, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. CosmosEpisodeRepository uses `CosmosException` in this file.

## Training

1. What is `CosmosEpisodeRepository` responsible for?
2. Which methods does `CosmosEpisodeRepository` expose?
3. What does the test `episodesWhoseDatabaseIsGoneFailNamingTheStepAndNotTheLesson` cover?

### Answers

1. Cosmos DB episodes, partitioned by what one query reads and named by the episode's id, so recording one again creates nothing.
2. `record`, `query`.
3. `episodesWhoseDatabaseIsGoneFailNamingTheStepAndNotTheLesson` in [backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepositoryIT.java](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepositoryIT.java) is the first test of `CosmosEpisodeRepository`. It exercises the behavior named by that method: episodes whose database is gone fail naming the step and not the lesson. [CosmosEpisodeRepositoryIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosEpisodeRepositoryIT.java) also runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md).
