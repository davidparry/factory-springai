# MongoMemoryCollections

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryCollections.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryCollections.java).

## The type

The collections the memory adapters share, their indexes, and transactions on them. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition, episode and lease writes are single-document writes outside one.

Public surface:

- `MongoMemoryCollections(MongoDatabaseFactory factory)`
- `void ensure()`: Creates any collection or index that is missing; running it again changes nothing.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, ClientSession, Filters, Updates, and Indexes. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition and lease writes are single-document writes, and a partial unique index keeps one active proposition per subject. MongoMemoryCollections uses `Document` in this file.
- **Spring Data MongoDB.** MongoDatabaseFactory, which Boot builds from the spring.mongodb settings. The module takes its database from it and opens the client sessions its transactions run in. The `MongoMemoryCollections` constructor takes `MongoDatabaseFactory`.

## Training

1. What is `MongoMemoryCollections` responsible for?
2. Which methods does `MongoMemoryCollections` expose?
3. Which project types use `MongoMemoryCollections`?

### Answers

1. The collections the memory adapters share, their indexes, and transactions on them.
2. `ensure`.
3. [MongoContextRepository](MongoContextRepository.md), [MongoEpisodeRepository](MongoEpisodeRepository.md), [MongoLeases](MongoLeases.md), [MongoMemoryAutoConfiguration](MongoMemoryAutoConfiguration.md), [MongoMemoryStore](MongoMemoryStore.md) and [MongoPropositionRepository](MongoPropositionRepository.md).
