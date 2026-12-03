# JTokkitTokenEstimator

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/JTokkitTokenEstimator.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/JTokkitTokenEstimator.java).

## The type

Spring AI's JTokkit estimator on `o200k_base`: exact for OpenAI's current models, and a close stand-in for Qwen and Claude, for the prompt guard's estimate of what a call sends.

Public surface:

- `int estimate(String text)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. JTokkitTokenEstimator implements `TokenCountEstimator`.
- **JTokkit.** The tokenizer under Spring AI's JTokkitTokenCountEstimator, which JTokkitTokenEstimator hands Embabel's prompt guard. EncodingType picks the o200k_base encoding. JTokkitTokenEstimator uses `EncodingType` in this file.
- **Spring AI `JTokkitTokenCountEstimator`.** A local token count on the o200k_base encoding. It is exact for current OpenAI models and a close stand-in for Qwen and Claude. JTokkitTokenEstimator uses `JTokkitTokenCountEstimator` in this file.

## Training

1. What is `JTokkitTokenEstimator` responsible for?
2. Which methods does `JTokkitTokenEstimator` expose?
3. Which project types use `JTokkitTokenEstimator`?

### Answers

1. Spring AI's JTokkit estimator on `o200k_base`: exact for OpenAI's current models, and a close stand-in for Qwen and Claude, for the prompt guard's estimate of what a call sends.
2. `estimate`.
3. [LlmConfig](../../config/LlmConfig.md).
