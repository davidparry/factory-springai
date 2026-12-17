# MongoEpisodeRepository

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoEpisodeRepository.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoEpisodeRepository.java).

## The type

MongoDB episodes, one document each keyed by the episode's id, so recording one again inserts nothing. A query reads one partition, newest first, through the index on its partition and recency key.

Public surface:

- `MongoEpisodeRepository(MongoMemoryCollections mongo)`
- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, ClientSession, Filters, Updates, and Indexes. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition and lease writes are single-document writes, and a partial unique index keeps one active proposition per subject. MongoEpisodeRepository uses `Document` in this file.

## Training

1. What is `MongoEpisodeRepository` responsible for?
2. Which methods does `MongoEpisodeRepository` expose?
3. Which suite tests `MongoEpisodeRepository`?

### Answers

1. MongoDB episodes, one document each keyed by the episode's id, so recording one again inserts nothing.
2. `record`, `query`.
3. [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoEpisodeRepositoryIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoEpisodeRepositoryIT.java) runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md) against `MongoEpisodeRepository`.
