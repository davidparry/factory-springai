# MongoPropositions

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoPropositions.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoPropositions.java).

## The type

MongoDB propositions: one document per DICE proposition, keyed by its id, holding its context, the proposition as JSON and the Base64 of its embedding.

Public surface:

- `MongoPropositions(MongoMemoryCollections collections, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, Filters, Updates, Indexes, and ReplaceOptions. A snapshot or a context save replaces its document only while the stored version is still the one expected, and a proposition is one document keyed by its id, indexed by its context. MongoPropositions uses `Document` in this file.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `MongoPropositions`: `EmbeddingService` in the constructor.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `MongoPropositions`: `Proposition` in `put`.

## Training

1. What is `MongoPropositions` responsible for?
2. Which class does `MongoPropositions` extend?
3. Which project types use `MongoPropositions`?
4. Which Embabel pieces does `MongoPropositions` use, and where?

### Answers

1. MongoDB propositions: one document per DICE proposition, keyed by its id, holding its context, the proposition as JSON and the Base64 of its embedding.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [MongoMemoryAutoConfiguration](MongoMemoryAutoConfiguration.md) and [MongoMemoryCollections](MongoMemoryCollections.md).
4. Embabel embeddings: `EmbeddingService` in the constructor. DICE propositions: `Proposition` in `put`.
