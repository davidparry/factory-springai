# JdbcImprovementStore

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStore.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStore.java).

## The type

Postgres improvement store: one row per pass, its replay, and its judgments. A lease takes the oldest pending pass with `FOR UPDATE SKIP LOCKED`, so a second instance skips a pass the first still holds.

Public surface:

- `JdbcImprovementStore(JdbcClient jdbc, TransactionTemplate transactions)`
- `UUID open(WorkId work, Instant now)`
- `void append(UUID passId, TurnDraft turn)`
- `List<ReplayTurn> turns(UUID passId)`
- `void finish(UUID passId, RunStatus status, String metrics)`
- `void discard(UUID passId)`
- `Optional<LeasedPass> lease(Instant now, Duration hold)`
- `void release(UUID passId)`
- `void saveJudgment(UUID passId, Judgment judgment)`
- `void replaceJudgment(UUID passId, Judgment judgment)`
- `List<Judgment> judgments(UUID passId)`
- `boolean deleteSuggestion(UUID passId, String agent)`
- `List<Judgment> recent(AgentId agent, int limit)`
- `void markJudged(UUID passId)`
- `List<PassView> list()`
- `Optional<PassView> get(UUID passId)`
- `int sweep(Instant olderThan)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. The `JdbcImprovementStore` constructor takes `JdbcClient`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `JdbcImprovementStore` constructor takes `TransactionTemplate`.

## Training

1. What is `JdbcImprovementStore` responsible for?
2. Which methods does `JdbcImprovementStore` expose?
3. What does the test `anEditWhosePathHoldsATabOrALineBreakIsRefusedAndTheEarlierJudgmentStays` cover?

### Answers

1. Postgres improvement store: one row per pass, its replay, and its judgments.
2. `open`, `append`, `turns`, `finish`, `discard`, `lease`, `release`, `saveJudgment`, `replaceJudgment`, `judgments`, `deleteSuggestion`, `recent`, `markJudged`, `list`, `get`, `sweep`.
3. `anEditWhosePathHoldsATabOrALineBreakIsRefusedAndTheEarlierJudgmentStays` in [backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStoreIT.java](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStoreIT.java) is the first test of `JdbcImprovementStore`. It exercises the behavior named by that method: an edit whose path holds a tab or a line break is refused and the earlier judgment stays. [JdbcImprovementStoreIT](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcImprovementStoreIT.java) also runs the 14 tests of [ImprovementStoreContract](../../contract/ImprovementStoreContract.md).
