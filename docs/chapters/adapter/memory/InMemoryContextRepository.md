# InMemoryContextRepository

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContextRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryContextRepository.java).

## The type

Contexts in this JVM's memory. Once more than `windowSize` are held, the one used least recently is dropped, so a long-lived process cannot grow without bound; that memory is lost.

Public surface:

- `int DEFAULT_WINDOW_SIZE = 1000`
- `InMemoryContextRepository()`
- `InMemoryContextRepository(int windowSize)`
- `MemoryContext create()`
- `MemoryContext createWithId(ContextId id)`
- `MemoryContext save(MemoryContext context)`
- `int addEntries(ContextId id, List<ContextEntry> entries)`
- `Optional<MemoryContext> findById(ContextId id)`
- `void delete(MemoryContext context)`

## Training

1. What is `InMemoryContextRepository` responsible for?
2. Which methods does `InMemoryContextRepository` expose?
3. What does the test `theWindowHoldsAtLeastOneContext` cover?

### Answers

1. Contexts in this JVM's memory.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. `theWindowHoldsAtLeastOneContext` in [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java) is the first test of `InMemoryContextRepository`. It exercises the behavior named by that method: the window holds at least one context. Other tests in that file: `anAdapterThatNamesNoWindowIsHeldToKeepingEveryContext`. [InMemoryContextRepositoryTest](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryContextRepositoryTest.java) also runs the 11 tests of [ContextRepositoryContract](../../contract/ContextRepositoryContract.md).
