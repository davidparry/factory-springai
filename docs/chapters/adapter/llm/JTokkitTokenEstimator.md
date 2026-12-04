# JTokkitTokenEstimator

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/JTokkitTokenEstimator.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/JTokkitTokenEstimator.java).

## The type

Spring AI's JTokkit estimator on `o200k_base`: exact for OpenAI's current models, and a close stand-in for Qwen and Claude, for the prompt guard's estimate of what a call sends.

Public surface:

- `int estimate(String text)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `JTokkitTokenEstimator`: `TokenCountEstimator`, which `JTokkitTokenEstimator` implements.
- **JTokkit.** The tokenizer under Spring AI's JTokkitTokenCountEstimator, which JTokkitTokenEstimator hands Embabel's prompt guard. EncodingType picks the o200k_base encoding. JTokkitTokenEstimator uses `EncodingType` in this file.
- **Spring AI `JTokkitTokenCountEstimator`.** A local token count on the o200k_base encoding. It is exact for current OpenAI models and a close stand-in for Qwen and Claude. JTokkitTokenEstimator uses `JTokkitTokenCountEstimator` in this file.

## Training

1. What is `JTokkitTokenEstimator` responsible for?
2. Which methods does `JTokkitTokenEstimator` expose?
3. Which project types use `JTokkitTokenEstimator`?
4. Which Embabel pieces does `JTokkitTokenEstimator` use, and where?

### Answers

1. Spring AI's JTokkit estimator on `o200k_base`: exact for OpenAI's current models, and a close stand-in for Qwen and Claude, for the prompt guard's estimate of what a call sends.
2. `estimate`.
3. [LlmConfig](../../config/LlmConfig.md).
4. Embabel model services: `TokenCountEstimator`, which `JTokkitTokenEstimator` implements.
