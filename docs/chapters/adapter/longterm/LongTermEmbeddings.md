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
- **Embabel roles.** How a call's role becomes a model. Embabel asks the RoleResolver on every call, and FactoryRoleResolver answers a step's role, its agent's id, with the first of the agent's models that is neither cooling down nor over a spend budget, as a RoleResolution naming the LlmService and its options; so when a try fails and the action runs again, the next try reaches the next model. A ModelSelectionCriteria names a model directly, as FreshAi and LongTermEmbeddings do. In `LongTermEmbeddings`: `DefaultModelSelectionCriteria` in `of`.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `LongTermEmbeddings`: `EmbeddingService` in `service`, the constructor, `of` and `with`; `ModelProvider` in `of`.

## Training

1. What is `LongTermEmbeddings` responsible for?
2. Which methods does `LongTermEmbeddings` expose?
3. What does the test `memoryEmbedsWithEmbabelsDefaultEmbeddingModel` cover?
4. Which Embabel pieces does `LongTermEmbeddings` use, and where?

### Answers

1. What long-term memory embeds propositions with: the embedding model Embabel names as its default, `embabel.models.default-embedding-model`.
2. `of`, `none`, `with`, `service`.
3. `memoryEmbedsWithEmbabelsDefaultEmbeddingModel` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermEmbeddingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/LongTermEmbeddingsTest.java) is the first test of `LongTermEmbeddings`. It exercises the behavior named by that method: memory embeds with embabels default embedding model. Other tests in that file: `withoutAReadyEmbeddingModelMemorySearchMatchesWords`, `everyCallGoesToAFreshAi`.
4. Embabel roles: `DefaultModelSelectionCriteria` in `of`. Embabel embeddings: `EmbeddingService` in `service`, the constructor, `of` and `with`; `ModelProvider` in `of`.
