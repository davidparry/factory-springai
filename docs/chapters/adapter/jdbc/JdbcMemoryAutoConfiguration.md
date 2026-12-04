# JdbcMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryAutoConfiguration.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryAutoConfiguration.java).

## The type

The Postgres adapters for each memory part whose backend is `jdbc`, on the `JdbcClient` and `TransactionTemplate` Boot builds from `spring.datasource.*`. Runs are kept by Embabel's `JdbcAgentProcessSnapshotStore` in the table its schema names, and long-term memory as DICE propositions. Boot runs the Flyway migrations before any `JdbcClient` is handed out, so these repositories never see a missing table.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend("jdbc")`.

Beans:

- `CheckedSnapshots jdbcSnapshots(JdbcTemplate template, JdbcClient jdbc)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "jdbc")`: Runs' snapshots, which Embabel restores a run from, and the index of those waiting.
- `ContextRepository jdbcContexts(JdbcClient jdbc, ContextCodec codec)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "jdbc")`
- `PropositionRepository jdbcPropositions(JdbcClient jdbc, LongTermEmbeddings embeddings)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "jdbc")`: Long-term memory's DICE propositions, embedded with Embabel's default embedding model.
- `ImprovementStore jdbcImprovementStore(JdbcClient jdbc, TransactionTemplate transactions)` when `@ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "jdbc")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-jdbc/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. JdbcMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. JdbcMemoryAutoConfiguration uses `Bean` in this file.
- **JDBC.** java.sql together with Spring JdbcClient and JdbcTemplate holds runs, contexts and propositions when a memory part uses jdbc: Embabel's JdbcAgentProcessSnapshotStore keeps each run's snapshot, JdbcContexts saves a context only while its row is still at the version it read, and JdbcPropositions keeps each proposition as a JSON row beside its embedding. JdbcMemoryAutoConfiguration uses `JdbcTemplate` in this file.
- **Embabel snapshot store.** The SPI a backend implements to keep each process's newest snapshot: save writes one only at the version it expects, and findLatestByProcessId reads it back. Embabel writes a run's snapshot when it waits and when it ends, never while it runs. Each board backend implements the SPI, Embabel's own JdbcAgentProcessSnapshotStore serves Postgres, CheckedSnapshots wraps each one, and SnapshotStoreContract holds them all to the same behaviour. In `JdbcMemoryAutoConfiguration`: `JdbcAgentProcessSnapshotStore` in `jdbcSnapshots`.
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `JdbcMemoryAutoConfiguration`: `ContextRepository` in `jdbcContexts`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `JdbcMemoryAutoConfiguration`: `PropositionRepository` in `jdbcPropositions`.

## Training

1. What is `JdbcMemoryAutoConfiguration` responsible for?
2. Which beans does `JdbcMemoryAutoConfiguration` define?
3. How is `JdbcMemoryAutoConfiguration` registered?
4. Which Embabel pieces does `JdbcMemoryAutoConfiguration` use, and where?

### Answers

1. The Postgres adapters for each memory part whose backend is `jdbc`, on the `JdbcClient` and `TransactionTemplate` Boot builds from `spring.datasource.*`.
2. `jdbcSnapshots`, `jdbcContexts`, `jdbcPropositions`, `jdbcImprovementStore`.
3. [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-jdbc/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports) in `backends/factory-jdbc` names it, so Spring Boot loads it as an auto-configuration.
4. Embabel snapshot store: `JdbcAgentProcessSnapshotStore` in `jdbcSnapshots`. Embabel contexts: `ContextRepository` in `jdbcContexts`. DICE proposition repository: `PropositionRepository` in `jdbcPropositions`.
