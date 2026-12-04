# WordEmbeddings

Package `com.davidparry.factory.testsupport`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/WordEmbeddings.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/testsupport/WordEmbeddings.java).

## The type

An embedding model for tests that counts a few words: texts that share them are near, texts that share none are far. Every text gets a small constant component, so no vector is zero.

Public surface:

- `List<String> WORDS`: The words each dimension counts, after the constant one.
- `float[] embed(String text)`
- `List<float[]> embed(List<String> texts)`
- `int getDimensions()`
- `String getName()`
- `String getProvider()`
- `PricingModel getPricingModel()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `WordEmbeddings`: `EmbeddingService`, which `WordEmbeddings` implements.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `WordEmbeddings`: `PricingModel` in `getPricingModel`.

## Training

1. What is `WordEmbeddings` responsible for?
2. Which methods does `WordEmbeddings` expose?
3. Which project types use `WordEmbeddings`?
4. Which Embabel pieces does `WordEmbeddings` use, and where?

### Answers

1. An embedding model for tests that counts a few words: texts that share them are near, texts that share none are far.
2. `embed`, `getDimensions`, `getName`, `getProvider`, `getPricingModel`.
3. [PropositionRepositoryContract](../contract/PropositionRepositoryContract.md).
4. Embabel embeddings: `EmbeddingService`, which `WordEmbeddings` implements. Embabel model services: `PricingModel` in `getPricingModel`.
