# JdbcMemoryAutoConfiguration

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryAutoConfiguration.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcMemoryAutoConfiguration.java).

## The type

The Postgres adapters for each memory part whose backend is `jdbc`, on the `JdbcClient` and `TransactionTemplate` Boot builds from `spring.datasource.*`. Boot runs the Flyway migrations before any `JdbcClient` is handed out, so these repositories never see a missing table.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend("jdbc")`.

Beans:

- `MemoryStore jdbcMemoryStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "jdbc")`
- `ContextRepository jdbcContextRepository(JdbcClient jdbc, TransactionTemplate transactions)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "jdbc")`
- `PropositionRepository jdbcPropositionRepository(JdbcClient jdbc, TransactionTemplate transactions, JsonMapper json)` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "jdbc")`
- `ContextLocks jdbcContextLocks(JdbcClient jdbc, TransactionTemplate transactions)` when `@ConditionalOnBackend(component = BackendComponent.LOCKS, value = "jdbc")`
- `ImprovementStore jdbcImprovementStore(JdbcClient jdbc, TransactionTemplate transactions)` when `@ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "jdbc")`
- `EpisodeRepository jdbcEpisodeRepository(JdbcClient jdbc, JsonMapper json)` when `@ConditionalOnBackend(component = BackendComponent.EPISODES, value = "jdbc")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-jdbc/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. JdbcMemoryAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. JdbcMemoryAutoConfiguration uses `Bean` in this file.
- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. JdbcMemoryAutoConfiguration uses `JdbcClient` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. JdbcMemoryAutoConfiguration uses `JsonMapper` in this file.

## Training

1. What is `JdbcMemoryAutoConfiguration` responsible for?
2. Which beans does `JdbcMemoryAutoConfiguration` define?
3. How is `JdbcMemoryAutoConfiguration` registered?

### Answers

1. The Postgres adapters for each memory part whose backend is `jdbc`, on the `JdbcClient` and `TransactionTemplate` Boot builds from `spring.datasource.*`.
2. `jdbcMemoryStore`, `jdbcContextRepository`, `jdbcPropositionRepository`, `jdbcContextLocks`, `jdbcImprovementStore`, `jdbcEpisodeRepository`.
3. [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-jdbc/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports) in `backends/factory-jdbc` names it, so Spring Boot loads it as an auto-configuration.
