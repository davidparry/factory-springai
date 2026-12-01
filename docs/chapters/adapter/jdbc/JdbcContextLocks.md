# JdbcContextLocks

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocks.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocks.java).

## The type

Postgres advisory locks, so every instance on the database takes its turn on a context. The work runs in one transaction that takes the lock first: the lock is released when the transaction ends, and the work's writes commit or roll back together.

Public surface:

- `JdbcContextLocks(JdbcClient jdbc, TransactionTemplate transactions)`
- `void withLock(ContextId context, Runnable work)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. The `JdbcContextLocks` constructor takes `JdbcClient`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `JdbcContextLocks` constructor takes `TransactionTemplate`.

## Training

1. What is `JdbcContextLocks` responsible for?
2. Which methods does `JdbcContextLocks` expose?
3. What does the test `theWorkCommitsOrRollsBackAsOne` cover?

### Answers

1. Postgres advisory locks, so every instance on the database takes its turn on a context.
2. `withLock`.
3. `theWorkCommitsOrRollsBackAsOne` in [backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocksIT.java](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocksIT.java) is the first test of `JdbcContextLocks`. It exercises the behavior named by that method: the work commits or rolls back as one. [JdbcContextLocksIT](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcContextLocksIT.java) also runs the 2 tests of [ContextLocksContract](../../contract/ContextLocksContract.md).
