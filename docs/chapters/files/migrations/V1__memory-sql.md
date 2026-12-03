# V1__memory.sql

Flyway migration in `backends/factory-jdbc`. Source: [backends/factory-jdbc/src/main/resources/db/migration/V1__memory.sql](../../../../backends/factory-jdbc/src/main/resources/db/migration/V1__memory.sql).

## The file

The first schema of the jdbc backend, which Flyway applies on the first startup a component uses jdbc: memory\_board and memory\_entry for the board, memory\_context, context\_entry and context\_binding for the contexts, and proposition for long-term memory, as 0.0.13 kept them before Embabel, and improvement\_pass, improvement\_turn and improvement\_judgment for the replay a finished pass leaves for the improvement workflow. publish\_note says why a remote pull request was not opened. branch and diff are the local change, kept even when no pull request was opened. V2\_\_embabel.sql drops the board, context and proposition tables and creates Embabel's and DICE's in their place; the improvement tables stay as this script made them.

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

1. The first schema of the jdbc backend, which Flyway applies on the first startup a component uses jdbc: memory\_board and memory\_entry for the board, memory\_context, context\_entry and context\_binding for the contexts, and proposition for long-term memory, as 0.0.13 kept them before Embabel, and improvement\_pass, improvement\_turn and improvement\_judgment for the replay a finished pass leaves for the improvement workflow.
2. `memory_board`, `memory_entry`, `memory_entry_work_slice`, `memory_context`, `context_entry`, `context_binding`, `proposition`, `proposition_context_subject`, `proposition_context_status`, `proposition_one_active_per_subject`, `improvement_pass`, `improvement_pass_state`, `improvement_turn`, `improvement_judgment`.
3. [JdbcContexts](../../adapter/jdbc/JdbcContexts.md), [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md) and [JdbcPropositions](../../adapter/jdbc/JdbcPropositions.md).
