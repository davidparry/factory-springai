# JdbcMemoryStore

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStore.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStore.java).

## The type

Postgres board: each work's head in a `memory_board` row and its entries in `memory_entry`, keyed by work and sequence. An append or hide is one transaction that locks the work's head row first, so a writer that did not pass the head it read is refused and nothing is stored.

Public surface:

- `JdbcMemoryStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock)`
- `long head(WorkId work)`
- `List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries)`
- `MemoryEntry hide(WorkId work, long expectedHead, long sequence)`
- `List<MemoryEntry> history(WorkId work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `JdbcMemoryStore` constructor takes `TransactionTemplate`.
- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. The `JdbcMemoryStore` constructor takes `JdbcClient`.

## Training

1. What is `JdbcMemoryStore` responsible for?
2. Which methods does `JdbcMemoryStore` expose?
3. What does the test `aFailedWriteNamesTheWorkAndNotThePayload` cover?

### Answers

1. Postgres board: each work's head in a `memory_board` row and its entries in `memory_entry`, keyed by work and sequence.
2. `head`, `append`, `hide`, `history`.
3. `aFailedWriteNamesTheWorkAndNotThePayload` in [backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStoreIT.java](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStoreIT.java) is the first test of `JdbcMemoryStore`. It exercises the behavior named by that method: a failed write names the work and not the payload. [JdbcMemoryStoreIT](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryStoreIT.java) also runs the 14 tests of [MemoryStoreContract](../../contract/MemoryStoreContract.md).
