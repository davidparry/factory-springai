# DynamoPropositions

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoPropositions.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoPropositions.java).

## The type

DynamoDB propositions: each DICE proposition is an item in its context's partition, holding the proposition as JSON and the Base64 of its embedding, and an index item in its own partition names that context. Both are written in one transaction, and every read is consistent.

Public surface:

- `DynamoPropositions(DynamoMemoryTables tables, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared spend, one item per recorded call, when factory.spend.backend is dynamodb, and the memory tables hold run snapshots, contexts and propositions when a memory part uses dynamodb. A snapshot or a context is one versioned document whose body may span several items, and a save writes them in one TransactWriteItems call on the condition that the version is still the one it read. A proposition and the index item naming its context go in one transaction too. DynamoPropositions uses `AttributeValue` in this file.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `DynamoPropositions`: `EmbeddingService` in the constructor.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `DynamoPropositions`: `Proposition` in `put`.

## Training

1. What is `DynamoPropositions` responsible for?
2. Which class does `DynamoPropositions` extend?
3. Which project types use `DynamoPropositions`?
4. Which Embabel pieces does `DynamoPropositions` use, and where?

### Answers

1. DynamoDB propositions: each DICE proposition is an item in its context's partition, holding the proposition as JSON and the Base64 of its embedding, and an index item in its own partition names that context.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. [DynamoMemoryAutoConfiguration](DynamoMemoryAutoConfiguration.md).
4. Embabel embeddings: `EmbeddingService` in the constructor. DICE propositions: `Proposition` in `put`.
