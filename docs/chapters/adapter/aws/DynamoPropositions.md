# DynamoPropositions

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoPropositions.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoPropositions.java).

## The type

DynamoDB propositions: each DICE proposition is an item in its context's partition, holding the proposition as JSON and the Base64 of its embedding, and an index item in its own partition names that context. Both are written in one transaction, and every read is consistent.

Public surface:

- `DynamoPropositions(DynamoMemoryTables tables, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. DynamoPropositions uses `AttributeValue` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `DynamoPropositions` constructor takes `EmbeddingService`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. DynamoPropositions uses `Proposition` in this file.

## Training

1. What is `DynamoPropositions` responsible for?
2. Which class does `DynamoPropositions` extend?
3. Which project types use `DynamoPropositions`?

### Answers

1. DynamoDB propositions: each DICE proposition is an item in its context's partition, holding the proposition as JSON and the Base64 of its embedding, and an index item in its own partition names that context.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [DynamoMemoryAutoConfiguration](DynamoMemoryAutoConfiguration.md).
