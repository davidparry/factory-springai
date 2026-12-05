# MongoContextRepository

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoContextRepository.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoContextRepository.java).

## The type

MongoDB contexts: a `contexts` document holds each context's bindings and `context_entries` its entries, unique on context and content key. A save replaces the entries and bindings in one transaction, so the last of two concurrent saves wins; `addEntries` only appends, in a transaction that writes the context document first, so a concurrent addition conflicts there and the driver retries it instead of letting it race for positions. Nothing is dropped to a window size.

Public surface:

- `MongoContextRepository(MongoMemoryCollections mongo)`
- `MemoryContext create()`
- `MemoryContext createWithId(ContextId id)`
- `MemoryContext save(MemoryContext context)`
- `int addEntries(ContextId id, List<ContextEntry> entries)`
- `Optional<MemoryContext> findById(ContextId id)`
- `void delete(MemoryContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, ClientSession, Filters, Updates, and Indexes. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition and lease writes are single-document writes, and a partial unique index keeps one active proposition per subject. MongoContextRepository uses `Document` in this file.

## Training

1. What is `MongoContextRepository` responsible for?
2. Which methods does `MongoContextRepository` expose?
3. Which suite tests `MongoContextRepository`?

### Answers

1. MongoDB contexts: a `contexts` document holds each context's bindings and `context_entries` its entries, unique on context and content key.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextRepositoryIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoContextRepositoryIT.java) runs the 11 tests of [ContextRepositoryContract](../../contract/ContextRepositoryContract.md) against `MongoContextRepository`.
