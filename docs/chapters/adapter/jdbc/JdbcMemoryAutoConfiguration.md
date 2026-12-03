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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. JdbcMemoryAutoConfiguration uses `JdbcAgentProcessSnapshotStore` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. JdbcMemoryAutoConfiguration uses `PropositionRepository` in this file.

## Training

1. What is `JdbcMemoryAutoConfiguration` responsible for?
2. Which beans does `JdbcMemoryAutoConfiguration` define?
3. How is `JdbcMemoryAutoConfiguration` registered?

### Answers

1. The Postgres adapters for each memory part whose backend is `jdbc`, on the `JdbcClient` and `TransactionTemplate` Boot builds from `spring.datasource.*`.
2. `jdbcSnapshots`, `jdbcContexts`, `jdbcPropositions`, `jdbcImprovementStore`.
3. [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-jdbc/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports) in `backends/factory-jdbc` names it, so Spring Boot loads it as an auto-configuration.
