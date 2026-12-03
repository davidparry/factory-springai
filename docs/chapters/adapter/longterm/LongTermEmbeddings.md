# LongTermEmbeddings

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermEmbeddings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/LongTermEmbeddings.java).

## The type

What long-term memory embeds propositions with: the embedding model Embabel names as its default, `embabel.models.default-embedding-model`. Without one, memory search matches words only.

Public surface:

- `static LongTermEmbeddings of(ModelProvider models)`: Embabel's default embedding model, or none when it has none ready.
- `static LongTermEmbeddings none()`
- `static LongTermEmbeddings with(EmbeddingService service)`
- `EmbeddingService service()`: The embedding service, or `null` when there is none.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. LongTermEmbeddings uses `Logger` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `LongTermEmbeddings.with` uses `EmbeddingService`.

## Training

1. What is `LongTermEmbeddings` responsible for?
2. Which methods does `LongTermEmbeddings` expose?
3. What does the test `memoryEmbedsWithEmbabelsDefaultEmbeddingModel` cover?

### Answers

1. What long-term memory embeds propositions with: the embedding model Embabel names as its default, `embabel.models.default-embedding-model`.
2. `of`, `none`, `with`, `service`.
3. `memoryEmbedsWithEmbabelsDefaultEmbeddingModel` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermEmbeddingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermEmbeddingsTest.java) is the first test of `LongTermEmbeddings`. It exercises the behavior named by that method: memory embeds with embabels default embedding model. Other tests in that file: `withoutAReadyEmbeddingModelMemorySearchMatchesWords`, `everyCallGoesToAFreshAi`.
