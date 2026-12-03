# MongoMemoryCollections

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryCollections.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryCollections.java).

## The type

The collections the memory adapters share, and their indexes. Every write is to one document, so none needs a transaction or a replica set. The collections 0.0.13 kept boards, contexts, locks and propositions in are left as they were.

Public surface:

- `MongoMemoryCollections(MongoDatabaseFactory factory)`
- `void ensure()`: Creates any collection or index that is missing; running it again changes nothing.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a context save replaces its document only while the stored version is still the one expected, and a proposition is one document keyed by its id, indexed by its context. MongoMemoryCollections uses `Document` in this file.
- **Spring Data MongoDB.** MongoDatabaseFactory, which Boot builds from the spring.mongodb settings. The module takes its database from it. The `MongoMemoryCollections` constructor takes `MongoDatabaseFactory`.

## Training

1. What is `MongoMemoryCollections` responsible for?
2. Which methods does `MongoMemoryCollections` expose?
3. What does the test `aCollectionAnotherInstanceCreatedFirstIsLeftToIt` cover?

### Answers

1. The collections the memory adapters share, and their indexes.
2. `ensure`.
3. `aCollectionAnotherInstanceCreatedFirstIsLeftToIt` in [backends/factory-mongodb/src/test/java/com/davidparry/factory/adapter/mongodb/MongoMemoryCollectionsTest.java](../../../../backends/factory-mongodb/src/test/java/com/davidparry/factory/adapter/mongodb/MongoMemoryCollectionsTest.java) is the first test of `MongoMemoryCollections`. It exercises the behavior named by that method: a collection another instance created first is left to it. Other tests in that file: `aCollectionThatCannotBeCreatedForAnyOtherReasonStopsTheStart`, `collectionsThatExistAreNotCreatedAgain`, `aDuplicateKeyIsKnownByItsCodeOrByItsWriteErrorsCategory`.
