# V2__memory_provenance.sql

Flyway migration in `backends/factory-jdbc`. Source: [backends/factory-jdbc/src/main/resources/db/migration/V2__memory_provenance.sql](../../../../backends/factory-jdbc/src/main/resources/db/migration/V2__memory_provenance.sql).

## The file

Where memory comes from: the authority a proposition was stated with and the time it held, and the board entry a context entry was promoted from. Every column is nullable, so a row written under V1 still reads: a proposition without an authority takes its producer's, one without a start holds from its creation, and a context entry without an origin was written in place.

Statements:

- `ALTER TABLE proposition`: The authority a proposition was stated with, and when it held; valid\_to stays null while it holds.
- `ALTER TABLE context_entry`: The board entry a context entry was promoted from, null for an entry written in place.
- `ALTER TABLE context_binding`: The same for the entry a binding names.

## Training

1. What does `V2__memory_provenance.sql` do?
2. Which statements does `V2__memory_provenance.sql` run?
3. Which classes use its tables?

### Answers

1. Where memory comes from: the authority a proposition was stated with and the time it held, and the board entry a context entry was promoted from.
2. `ALTER TABLE proposition`, `ALTER TABLE context_entry`, `ALTER TABLE context_binding`.
3. [JdbcContextRepository](../../adapter/jdbc/JdbcContextRepository.md) and [JdbcPropositionRepository](../../adapter/jdbc/JdbcPropositionRepository.md).
