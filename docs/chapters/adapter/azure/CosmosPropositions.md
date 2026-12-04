# CosmosPropositions

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosPropositions.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosPropositions.java).

## The type

Cosmos DB propositions: one document per DICE proposition, whose id is the proposition's, holding its context, the proposition as JSON and the Base64 of its embedding.

Public surface:

- `CosmosPropositions(CosmosMemoryContainers containers, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient and CosmosContainer in gateway mode. A run's snapshot and a context are each one document, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. A proposition is one document in its context's partition. CosmosPropositions uses `SqlParameter` in this file.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `CosmosPropositions`: `EmbeddingService` in the constructor.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `CosmosPropositions`: `Proposition` in `put`.

## Training

1. What is `CosmosPropositions` responsible for?
2. Which class does `CosmosPropositions` extend?
3. Which project types use `CosmosPropositions`?
4. Which Embabel pieces does `CosmosPropositions` use, and where?

### Answers

1. Cosmos DB propositions: one document per DICE proposition, whose id is the proposition's, holding its context, the proposition as JSON and the Base64 of its embedding.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [CosmosMemoryAutoConfiguration](CosmosMemoryAutoConfiguration.md).
4. Embabel embeddings: `EmbeddingService` in the constructor. DICE propositions: `Proposition` in `put`.
