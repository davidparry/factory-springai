# AnthropicModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/AnthropicModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/AnthropicModels.java).

## The type

Claude models through Embabel's `AnthropicModelFactory`. Effort becomes a thinking budget, and `prompt-cache` becomes Embabel's Anthropic caching.

Public surface:

- `AnthropicModels(AnthropicModelFactory factory)`
- `ModelProvider provider()`
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`
- `LlmOptions tune(LlmOptions options, ModelSettings settings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Anthropic client.** AnthropicCacheTtl, the lifetime of what Embabel's Anthropic caching writes: five minutes, or an hour when prompt-cache-ttl is 1h. AnthropicModels uses `AnthropicCacheTtl` in this file.
- **Embabel Claude and OpenAI models.** Embabel's model factories for Claude and for OpenAI-compatible APIs. AnthropicModels builds Claude's services with AnthropicModelFactory and turns a model's prompt-cache setting into AnthropicCachingConfig, and OpenAiModels builds OpenAI's with OpenAiCompatibleModelFactory and passes a model's reasoning effort. In `AnthropicModels`: `AnthropicCachingConfig` and `AnthropicCachingConfigKt` in `tune`; `AnthropicModelFactory` in `factory` and the constructor.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `AnthropicModels`: `LlmService` and `PricingModel` in `build`; `Thinking` in `tune`.
- **Embabel chat messages.** The messages of a model conversation and their roles. ReplayRecorder records each message a step sent for the improvement loop, and AnthropicModels sets Claude's prompt-cache time for each MessageRole. In `AnthropicModels`: `MessageRole` in `tune`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `AnthropicModels`: `LlmOptions` in `tune`.

## Training

1. What is `AnthropicModels` responsible for?
2. Which methods does `AnthropicModels` expose?
3. What does the test `anEffortThatLeavesNothingOfMaxTokensIsRefused` cover?
4. Which Embabel pieces does `AnthropicModels` use, and where?

### Answers

1. Claude models through Embabel's `AnthropicModelFactory`.
2. `provider`, `build`, `tune`.
3. `anEffortThatLeavesNothingOfMaxTokensIsRefused` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/AnthropicModelsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/AnthropicModelsTest.java) is the first test of `AnthropicModels`. It exercises the behavior named by that method: an effort that leaves nothing of max tokens is refused. Other tests in that file: `effortThinksForItsBudgetAndTheConversationCacheKeepsEveryMessageForAnHour`, `theSystemCacheKeepsTheDefaultLifetime`, `withoutEffortOrCacheTheOptionsAreUnchanged`.
4. Embabel Claude and OpenAI models: `AnthropicCachingConfig` and `AnthropicCachingConfigKt` in `tune`; `AnthropicModelFactory` in `factory` and the constructor. Embabel model services: `LlmService` and `PricingModel` in `build`; `Thinking` in `tune`. Embabel chat messages: `MessageRole` in `tune`. Embabel prompt runner: `LlmOptions` in `tune`.
