# JdbcPropositionRepository

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepository.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepository.java).

## The type

Postgres propositions: one `proposition` row each, its id a GUID assigned here, and a partial unique index on context and subject that refuses a second active proposition on a subject. A query narrows only the context in SQL; type, status, decay, text hits and order stay in `PropositionQuery.select`. A row written before V2 has no authority and no validity: it reads back with its producer's authority, holding since it was created.

Public surface:

- `JdbcPropositionRepository(JdbcClient jdbc, TransactionTemplate transactions, JsonMapper json)`
- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient holds the board, contexts and propositions when a memory part uses jdbc, and takes the Postgres advisory lock JdbcContextLocks holds for the length of one transaction. The `JdbcPropositionRepository` constructor takes `JdbcClient`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `JdbcPropositionRepository` constructor takes `TransactionTemplate`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `JdbcPropositionRepository` constructor takes `JsonMapper`.

## Training

1. What is `JdbcPropositionRepository` responsible for?
2. Which methods does `JdbcPropositionRepository` expose?
3. What does the test `aRowWhoseSourcesAreNotTheJsonThisAdapterWritesFailsToRead` cover?

### Answers

1. Postgres propositions: one `proposition` row each, its id a GUID assigned here, and a partial unique index on context and subject that refuses a second active proposition on a subject.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `aRowWhoseSourcesAreNotTheJsonThisAdapterWritesFailsToRead` in [backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java) is the first test of `JdbcPropositionRepository`. It exercises the behavior named by that method: a row whose sources are not the json this adapter writes fails to read. Other tests in that file: `aRowWrittenBeforeProvenanceTakesItsProducersAuthorityAndHoldsSinceItWasCreated`. [JdbcPropositionRepositoryIT](../../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java) also runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).
