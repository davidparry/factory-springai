# JdbcContextRepository

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepository.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepository.java).

## The type

Postgres contexts: a `memory_context` row per context, its entries in `context_entry` by position and its bindings in `context_binding`, each with the board entry it was promoted from in `origin_work` and `origin_sequence`, null when it has none. A save replaces the stored entries and bindings with a copy of what was passed, in one transaction; `addEntries` only appends. Nothing is dropped to a window size.

Public surface:

- `JdbcContextRepository(JdbcClient jdbc, TransactionTemplate transactions)`
- `MemoryContext create()`
- `MemoryContext createWithId(ContextId id)`
- `MemoryContext save(MemoryContext context)`
- `int addEntries(ContextId id, List<ContextEntry> entries)`: Locks the context's row, so concurrent additions to one context queue instead of racing for positions.
- `Optional<MemoryContext> findById(ContextId id)`
- `void delete(MemoryContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. The `JdbcContextRepository` constructor takes `JdbcClient`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `JdbcContextRepository` constructor takes `TransactionTemplate`.

## Training

1. What is `JdbcContextRepository` responsible for?
2. Which methods does `JdbcContextRepository` expose?
3. What does the test `everySavedEntryIsKept` cover?

### Answers

1. Postgres contexts: a `memory_context` row per context, its entries in `context_entry` by position and its bindings in `context_binding`, each with the board entry it was promoted from in `origin_work` and `origin_sequence`, null when it has none.
2. `create`, `createWithId`, `save`, `addEntries`, `findById`, `delete`.
3. `everySavedEntryIsKept` in [backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java) is the first test of `JdbcContextRepository`. It exercises the behavior named by that method: every saved entry is kept. [JdbcContextRepositoryIT](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextRepositoryIT.java) also runs the 12 tests of [ContextRepositoryContract](../../contract/ContextRepositoryContract.md).
