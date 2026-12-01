# V1__memory.sql

Flyway migration in `backends/factory-jdbc`. Source: [backends/factory-jdbc/src/main/resources/db/migration/V1__memory.sql](../../../../backends/factory-jdbc/src/main/resources/db/migration/V1__memory.sql).

## The file

The tables the jdbc backend keeps memory in, which Flyway creates on the first startup a component uses jdbc: memory\_board and memory\_entry for the board JdbcMemoryStore keeps, memory\_context, context\_entry and context\_binding for the contexts of JdbcContextRepository, and proposition for the long-term memory of JdbcPropositionRepository, and improvement\_pass, improvement\_turn and improvement\_judgment for the replay a finished pass leaves for the improvement workflow. publish\_note says why a remote pull request was not opened. branch and diff are the local change, kept even when no pull request was opened. One active proposition per subject is a unique index on proposition. The context locks need no table: they are Postgres advisory locks. Nothing is deployed, so this script is the whole schema.

Statements:

- `CREATE TABLE memory_board`
- `CREATE TABLE memory_entry`
- `CREATE INDEX memory_entry_work_slice ON memory_entry`
- `CREATE TABLE memory_context`
- `CREATE TABLE context_entry`
- `CREATE TABLE context_binding`
- `CREATE TABLE proposition`
- `CREATE INDEX proposition_context_subject ON proposition`
- `CREATE INDEX proposition_context_status ON proposition`
- `CREATE UNIQUE INDEX proposition_one_active_per_subject ON proposition`
- `CREATE TABLE improvement_pass`
- `CREATE INDEX improvement_pass_state ON improvement_pass`
- `CREATE TABLE improvement_turn`
- `CREATE TABLE improvement_judgment`

## Training

1. What does `V1__memory.sql` do?
2. Which tables and indexes does `V1__memory.sql` create?
3. Which classes use its tables?

### Answers

1. The tables the jdbc backend keeps memory in, which Flyway creates on the first startup a component uses jdbc: memory\_board and memory\_entry for the board JdbcMemoryStore keeps, memory\_context, context\_entry and context\_binding for the contexts of JdbcContextRepository, and proposition for the long-term memory of JdbcPropositionRepository, and improvement\_pass, improvement\_turn and improvement\_judgment for the replay a finished pass leaves for the improvement workflow.
2. `memory_board`, `memory_entry`, `memory_entry_work_slice`, `memory_context`, `context_entry`, `context_binding`, `proposition`, `proposition_context_subject`, `proposition_context_status`, `proposition_one_active_per_subject`, `improvement_pass`, `improvement_pass_state`, `improvement_turn`, `improvement_judgment`.
3. [JdbcContextRepository](../../adapter/jdbc/JdbcContextRepository.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md), [JdbcMemoryStore](../../adapter/jdbc/JdbcMemoryStore.md) and [JdbcPropositionRepository](../../adapter/jdbc/JdbcPropositionRepository.md).
