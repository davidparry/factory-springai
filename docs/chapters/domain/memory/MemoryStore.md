# MemoryStore

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/MemoryStore.java).

## The type

The board agents share for one piece of work: an append-only log of typed entries per `WorkId`, each in a named slice, that agents and the run read and write. Every append and hide passes the head its writer read and is refused with `MemoryConflictException`, storing nothing, if the board has moved since, so a writer working from a stale board cannot bury a newer entry.

Public surface:

- `int MAX_PAYLOAD_BYTES = 350 * 1024`: The most bytes one entry's payload may take and still fit on every board backend: DynamoDB's 400 KB item, less room for the entry's other attributes.
- `long head(WorkId work)`: The board's current head, which every append and hide passes back as `expectedHead`; 0 for a board nobody has written to.
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`: Stores `entries` in order as the board's next entries, if its head is still `expectedHead`, and returns them as stored.
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`: Takes the entry with this `sequence` out of every read, if the board's head is still `expectedHead`, and returns it marked hidden; it stays in `history`.
- `List<MemoryEntry> history(WorkId work)`: Every entry on the board, hidden ones included, oldest first.
- `default List<MemoryEntry> visible(WorkId work, MemoryId slice)`: Entries of the slice that are not hidden, oldest first.
- `default Optional<MemoryEntry> latest(WorkId work, MemoryId slice)`: The newest entry of the slice that is not hidden, or empty when there is none.

Implemented by [CosmosMemoryStore](../../adapter/azure/CosmosMemoryStore.md), [DynamoMemoryStore](../../adapter/aws/DynamoMemoryStore.md), [InMemoryMemoryStore](../../adapter/memory/InMemoryMemoryStore.md), [JdbcMemoryStore](../../adapter/jdbc/JdbcMemoryStore.md), [MongoMemoryStore](../../adapter/mongodb/MongoMemoryStore.md), [ObservedMemoryStore](../../adapter/memory/ObservedMemoryStore.md) and [RedisMemoryStore](../../adapter/redis/RedisMemoryStore.md).

The shared test suite for implementations is [MemoryStoreContract](../../contract/MemoryStoreContract.md).

## Training

1. What is `MemoryStore` responsible for?
2. Which methods does `MemoryStore` expose?
3. Which classes implement `MemoryStore`?

### Answers

1. The board agents share for one piece of work: an append-only log of typed entries per `WorkId`, each in a named slice, that agents and the run read and write.
2. `head`, `append`, `hide`, `history`, `visible`, `latest`.
3. `CosmosMemoryStore`, `DynamoMemoryStore`, `InMemoryMemoryStore`, `JdbcMemoryStore`, `MongoMemoryStore`, `ObservedMemoryStore`, `RedisMemoryStore`.
