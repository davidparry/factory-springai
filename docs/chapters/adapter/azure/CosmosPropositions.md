# CosmosPropositions

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosPropositions.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosPropositions.java).

## The type

Cosmos DB propositions: one document per DICE proposition, whose id is the proposition's, holding its context, the proposition as JSON and the Base64 of its embedding.

Public surface:

- `CosmosPropositions(CosmosMemoryContainers containers, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient and CosmosContainer in gateway mode. A run's snapshot and a context are each one document, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. A proposition is one document in its context's partition. CosmosPropositions uses `SqlParameter` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `CosmosPropositions` constructor takes `EmbeddingService`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. CosmosPropositions uses `Proposition` in this file.

## Training

1. What is `CosmosPropositions` responsible for?
2. Which class does `CosmosPropositions` extend?
3. Which project types use `CosmosPropositions`?

### Answers

1. Cosmos DB propositions: one document per DICE proposition, whose id is the proposition's, holding its context, the proposition as JSON and the Base64 of its embedding.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [CosmosMemoryAutoConfiguration](CosmosMemoryAutoConfiguration.md).
