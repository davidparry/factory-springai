# V2__embabel.sql

Flyway migration in `backends/factory-jdbc`. Source: [backends/factory-jdbc/src/main/resources/db/migration/V2__embabel.sql](../../../../backends/factory-jdbc/src/main/resources/db/migration/V2__embabel.sql).

## The file

Runs are Embabel agent processes, kept as snapshots, memory contexts are Embabel contexts kept as one document each, and long-term memory is DICE propositions, each a JSON document with the Base64 of its embedding. The boards, contexts and propositions 0.0.13 kept are not carried over.

Statements:

- `DROP TABLE context_binding`
- `DROP TABLE context_entry`
- `DROP TABLE memory_context`
- `DROP TABLE memory_entry`
- `DROP TABLE memory_board`
- `DROP TABLE proposition`
- `CREATE TABLE proposition`
- `CREATE INDEX proposition_context ON proposition`
- `CREATE TABLE agent_process_snapshots`: Embabel's schema for JdbcAgentProcessSnapshotStore, from com/embabel/agent/jdbc/schema.sql.
- `CREATE INDEX idx_agent_process_snapshots_parent_id ON agent_process_snapshots`
- `CREATE INDEX agent_process_snapshots_status ON agent_process_snapshots`
- `CREATE TABLE memory_context`

## Training

1. What does `V2__embabel.sql` do?
2. Which statements does `V2__embabel.sql` run?
3. Which classes use its tables?

### Answers

1. Runs are Embabel agent processes, kept as snapshots, memory contexts are Embabel contexts kept as one document each, and long-term memory is DICE propositions, each a JSON document with the Base64 of its embedding.
2. `DROP TABLE context_binding`, `DROP TABLE context_entry`, `DROP TABLE memory_context`, `DROP TABLE memory_entry`, `DROP TABLE memory_board`, `DROP TABLE proposition`, `CREATE TABLE proposition`, `CREATE INDEX proposition_context`, `CREATE TABLE agent_process_snapshots`, `CREATE INDEX idx_agent_process_snapshots_parent_id`, `CREATE INDEX agent_process_snapshots_status`, `CREATE TABLE memory_context`.
3. [JdbcContexts](../../adapter/jdbc/JdbcContexts.md), [JdbcPropositions](../../adapter/jdbc/JdbcPropositions.md) and [JdbcSnapshotIndex](../../adapter/jdbc/JdbcSnapshotIndex.md).
