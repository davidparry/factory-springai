# MongoMemoryStore

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryStore.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoMemoryStore.java).

## The type

MongoDB board: a `boards` document holds each work's head and `board_entries` holds the entries, unique on work and sequence. An append or hide is one transaction that moves the head only from the value the writer read, so a writer that did not pass the head it read is refused and nothing is stored.

Public surface:

- `MongoMemoryStore(MongoMemoryCollections mongo, Clock clock)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, ClientSession, Filters, Updates, and Indexes. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition and lease writes are single-document writes, and a partial unique index keeps one active proposition per subject. MongoMemoryStore uses `Document` in this file.

## Training

1. What is `MongoMemoryStore` responsible for?
2. Which methods does `MongoMemoryStore` expose?
3. Which suite tests `MongoMemoryStore`?

### Answers

1. MongoDB board: a `boards` document holds each work's head and `board_entries` holds the entries, unique on work and sequence.
2. `head`, `append`, `hide`, `history`.
3. [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryStoreIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoMemoryStoreIT.java) runs the 14 tests of [MemoryStoreContract](../../contract/MemoryStoreContract.md) against `MongoMemoryStore`.
