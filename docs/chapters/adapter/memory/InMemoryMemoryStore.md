# InMemoryMemoryStore

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryMemoryStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryMemoryStore.java).

## The type

Boards in this process's memory: the `MemoryStore` when the board's backend is `memory`, the default, so every board is lost when the process stops. It passes the same `MemoryStoreContract` as the stores that keep boards outside the process.

Public surface:

- `InMemoryMemoryStore(Clock clock)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`

## Training

1. What is `InMemoryMemoryStore` responsible for?
2. Which methods does `InMemoryMemoryStore` expose?
3. What does the test `needsAClockToStampEntries` cover?

### Answers

1. Boards in this process's memory: the `MemoryStore` when the board's backend is `memory`, the default, so every board is lost when the process stops.
2. `head`, `append`, `hide`, `history`.
3. `needsAClockToStampEntries` in [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMemoryStoreTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMemoryStoreTest.java) is the first test of `InMemoryMemoryStore`. It exercises the behavior named by that method: needs a clock to stamp entries. [InMemoryMemoryStoreTest](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryMemoryStoreTest.java) also runs the 14 tests of [MemoryStoreContract](../../contract/MemoryStoreContract.md).
