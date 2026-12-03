# JdbcSnapshotIndex

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcSnapshotIndex.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcSnapshotIndex.java).

## The type

Reads the waiting processes off the `agent_process_snapshots` table Embabel's jdbc store writes.

Public surface:

- `JdbcSnapshotIndex(JdbcClient jdbc)`
- `List<String> waiting()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient and JdbcTemplate holds runs, contexts and propositions when a memory part uses jdbc: Embabel's JdbcAgentProcessSnapshotStore keeps each run's snapshot, JdbcContexts saves a context only while its row is still at the version it read, and JdbcPropositions keeps each proposition as a JSON row beside its embedding. The `JdbcSnapshotIndex` constructor takes `JdbcClient`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. JdbcSnapshotIndex uses `AgentProcessStatusCode` in this file.

## Training

1. What is `JdbcSnapshotIndex` responsible for?
2. Which methods does `JdbcSnapshotIndex` expose?
3. Which project types use `JdbcSnapshotIndex`?

### Answers

1. Reads the waiting processes off the `agent_process_snapshots` table Embabel's jdbc store writes.
2. `waiting`.
3. [JdbcMemoryAutoConfiguration](JdbcMemoryAutoConfiguration.md).
