# JdbcContexts

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcContexts.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcContexts.java).

## The type

Postgres contexts: one `memory_context` row per context, holding its version and its objects as one JSON array. A factory context is saved only while its row is still at the version it was read at; any other context is saved over whatever is stored.

Public surface:

- `JdbcContexts(JdbcClient jdbc, ContextCodec codec)`
- `Context create()`
- `Context createWithId(String id)`
- `Context save(Context context)`
- `Context findById(String id)`
- `void delete(Context context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. JdbcContexts uses `DuplicateKeyException` in this file.
- **JDBC.** java.sql together with Spring JdbcClient and JdbcTemplate holds runs, contexts and propositions when a memory part uses jdbc: Embabel's JdbcAgentProcessSnapshotStore keeps each run's snapshot, JdbcContexts saves a context only while its row is still at the version it read, and JdbcPropositions keeps each proposition as a JSON row beside its embedding. The `JdbcContexts` constructor takes `JdbcClient`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. JdbcContexts implements `ContextRepository`.

## Training

1. What is `JdbcContexts` responsible for?
2. Which methods does `JdbcContexts` expose?
3. Which project types use `JdbcContexts`?

### Answers

1. Postgres contexts: one `memory_context` row per context, holding its version and its objects as one JSON array.
2. `create`, `createWithId`, `save`, `findById`, `delete`.
3. [JdbcMemoryAutoConfiguration](JdbcMemoryAutoConfiguration.md).
