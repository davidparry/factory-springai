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

- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. WordEmbeddings implements `EmbeddingService`.

## Training

1. What is `WordEmbeddings` responsible for?
2. Which methods does `WordEmbeddings` expose?
3. Which project types use `WordEmbeddings`?

### Answers

1. An embedding model for tests that counts a few words: texts that share them are near, texts that share none are far.
2. `embed`, `getDimensions`, `getName`, `getProvider`, `getPricingModel`.
3. [PropositionRepositoryContract](../contract/PropositionRepositoryContract.md).
