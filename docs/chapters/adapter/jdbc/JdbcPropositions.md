# JdbcPropositions

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcPropositions.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcPropositions.java).

## The type

Postgres propositions: one `proposition` row per DICE proposition, holding it as a JSON document under its id and context, with the Base64 of its embedding beside it.

Public surface:

- `JdbcPropositions(JdbcClient jdbc, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient and JdbcTemplate holds runs, contexts and propositions when a memory part uses jdbc: Embabel's JdbcAgentProcessSnapshotStore keeps each run's snapshot, JdbcContexts saves a context only while its row is still at the version it read, and JdbcPropositions keeps each proposition as a JSON row beside its embedding. The `JdbcPropositions` constructor takes `JdbcClient`.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `JdbcPropositions`: `EmbeddingService` in the constructor.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `JdbcPropositions`: `Proposition` in `put`.

## Training

1. What is `JdbcPropositions` responsible for?
2. Which class does `JdbcPropositions` extend?
3. Which project types use `JdbcPropositions`?
4. Which Embabel pieces does `JdbcPropositions` use, and where?

### Answers

1. Postgres propositions: one `proposition` row per DICE proposition, holding it as a JSON document under its id and context, with the Base64 of its embedding beside it.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [JdbcMemoryAutoConfiguration](JdbcMemoryAutoConfiguration.md).
4. Embabel embeddings: `EmbeddingService` in the constructor. DICE propositions: `Proposition` in `put`.
