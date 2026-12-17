# V3__episodes.sql

Flyway migration in `backends/factory-jdbc`. Source: [backends/factory-jdbc/src/main/resources/db/migration/V3__episodes.sql](../../../../backends/factory-jdbc/src/main/resources/db/migration/V3__episodes.sql).

## The file

Episodes: what each step of a finished run did and how it ended, one row each. The id is the SHA-256 of where the episode came from, so recording it again inserts nothing. A query reads one partition, a tenant, factory, project, agent and contract version, newest first; the repository a run read is kept but partitions nothing. evidence holds the board sequences that show the episode, and contexts the memory contexts its run published to, each as a JSON array.

Statements:

- `CREATE TABLE episode`
- `CREATE INDEX episode_partition ON episode`

## Training

1. What does `V3__episodes.sql` do?
2. Which tables and indexes does `V3__episodes.sql` create?
3. Which classes use its tables?

### Answers

1. Episodes: what each step of a finished run did and how it ended, one row each.
2. `episode`, `episode_partition`.
3. [JdbcEpisodeRepository](../../adapter/jdbc/JdbcEpisodeRepository.md).
