# ProviderModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ProviderModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ProviderModels.java).

## The type

Builds Embabel `LlmService`s for one provider, from the factory's model settings. A provider whose key or URL is not configured has no bean, and a model on it fails startup.

Public surface:

- `ModelProvider provider()`
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`: The service that calls `settings`' model, priced at `pricing`.
- `default void check(ModelSettings settings, String where)`: Fails startup when this provider cannot serve `settings`, saying what to change, where `where` names the setting.
- `default LlmOptions tune(LlmOptions options, ModelSettings settings)`: `options` with what only this provider understands of `settings`, such as prompt caching or reasoning effort.

Implemented by [AnthropicModels](AnthropicModels.md), [ModelJarsModels](../modeljars/ModelJarsModels.md), [OllamaModels](OllamaModels.md) and [OpenAiModels](OpenAiModels.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `ProviderModels`: `LlmService` and `PricingModel` in `build`.
- **Embabel prompt runner.** One model call from an action. AgentPack opens a step's runner on LlmOptions.withLlmForRole and the agent's id, so the role resolver picks its model. rendering renders the pack's Jinja template from the step's values as the message, withSystemPrompt adds the system template TemplateRenderer renders, prompt contributors add the current date and long-term memory, and createObject binds the reply to the step's record, asking the model once more with what was wrong when the reply breaks the record's constraints. Each call that answers is an LlmInvocation on the process. Outside a run, Ai asks a model the same way, as FreshAi does for DICE. In `ProviderModels`: `LlmOptions` in `tune`.

## Training

1. What is `ProviderModels` responsible for?
2. Which methods does `ProviderModels` expose?
3. Which classes implement `ProviderModels`?
4. Which Embabel pieces does `ProviderModels` use, and where?

### Answers

1. Builds Embabel `LlmService`s for one provider, from the factory's model settings.
2. `provider`, `build`, `check`, `tune`.
3. `AnthropicModels`, `ModelJarsModels`, `OllamaModels`, `OpenAiModels`.
4. Embabel model services: `LlmService` and `PricingModel` in `build`. Embabel prompt runner: `LlmOptions` in `tune`.
