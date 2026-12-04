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
- **Embabel process repository.** The processes the platform knows, each with its AgentProcessStatusCode: NOT_STARTED, RUNNING, WAITING, PAUSED, COMPLETED, FAILED, TERMINATED, KILLED or STUCK. A process this instance does not hold is rebuilt from its newest snapshot. EmbabelRuns and HumanDesk save a process through it after changing its blackboard, RunStates maps each status code onto the run's status, and each snapshot store keeps a snapshot's code, so the runs that are waiting can be listed without restoring them. In `JdbcSnapshotIndex`: `AgentProcessStatusCode` in `waiting`.

## Training

1. What is `JdbcSnapshotIndex` responsible for?
2. Which methods does `JdbcSnapshotIndex` expose?
3. Which project types use `JdbcSnapshotIndex`?
4. Which Embabel pieces does `JdbcSnapshotIndex` use, and where?

### Answers

1. Reads the waiting processes off the `agent_process_snapshots` table Embabel's jdbc store writes.
2. `waiting`.
3. [JdbcMemoryAutoConfiguration](JdbcMemoryAutoConfiguration.md).
4. Embabel process repository: `AgentProcessStatusCode` in `waiting`.
