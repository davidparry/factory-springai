# JdbcEpisodeRepository

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcEpisodeRepository.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcEpisodeRepository.java).

## The type

Postgres episodes: one row each in `episode`, keyed by the episode's id, so recording one again inserts nothing. A query reads one partition through the index on its tenant, factory, project, agent, contract version and end.

Public surface:

- `JdbcEpisodeRepository(JdbcClient jdbc, JsonMapper json)`
- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. The `JdbcEpisodeRepository` constructor takes `JdbcClient`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `JdbcEpisodeRepository` constructor takes `JsonMapper`.

## Training

1. What is `JdbcEpisodeRepository` responsible for?
2. Which methods does `JdbcEpisodeRepository` expose?
3. Which suite tests `JdbcEpisodeRepository`?

### Answers

1. Postgres episodes: one row each in `episode`, keyed by the episode's id, so recording one again inserts nothing.
2. `record`, `query`.
3. [backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcEpisodeRepositoryIT.java](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcEpisodeRepositoryIT.java) runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md) against `JdbcEpisodeRepository`.
