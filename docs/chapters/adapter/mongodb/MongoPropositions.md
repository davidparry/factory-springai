# MongoPropositions

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoPropositions.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoPropositions.java).

## The type

MongoDB propositions: one document per DICE proposition, keyed by its id, holding its context, the proposition as JSON and the Base64 of its embedding.

Public surface:

- `MongoPropositions(MongoMemoryCollections collections, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a context save replaces its document only while the stored version is still the one expected, and a proposition is one document keyed by its id, indexed by its context. MongoPropositions uses `Document` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `MongoPropositions` constructor takes `EmbeddingService`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. MongoPropositions uses `Proposition` in this file.

## Training

1. What is `MongoPropositions` responsible for?
2. Which class does `MongoPropositions` extend?
3. Which project types use `MongoPropositions`?

### Answers

1. MongoDB propositions: one document per DICE proposition, keyed by its id, holding its context, the proposition as JSON and the Base64 of its embedding.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [MongoMemoryAutoConfiguration](MongoMemoryAutoConfiguration.md) and [MongoMemoryCollections](MongoMemoryCollections.md).
