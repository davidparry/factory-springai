# JdbcPropositions

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcPropositions.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcPropositions.java).

## The type

Postgres propositions: one `proposition` row per DICE proposition, holding it as a JSON document under its id and context, with the Base64 of its embedding beside it.

Public surface:

- `JdbcPropositions(JdbcClient jdbc, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDBC.** java.sql together with Spring JdbcClient and JdbcTemplate holds runs, contexts and propositions when a memory part uses jdbc: Embabel's JdbcAgentProcessSnapshotStore keeps each run's snapshot, JdbcContexts saves a context only while its row is still at the version it read, and JdbcPropositions keeps each proposition as a JSON row beside its embedding. The `JdbcPropositions` constructor takes `JdbcClient`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `JdbcPropositions` constructor takes `EmbeddingService`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. JdbcPropositions uses `Proposition` in this file.

## Training

1. What is `JdbcPropositions` responsible for?
2. Which class does `JdbcPropositions` extend?
3. Which project types use `JdbcPropositions`?

### Answers

1. Postgres propositions: one `proposition` row per DICE proposition, holding it as a JSON document under its id and context, with the Base64 of its embedding beside it.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [JdbcMemoryAutoConfiguration](JdbcMemoryAutoConfiguration.md).
