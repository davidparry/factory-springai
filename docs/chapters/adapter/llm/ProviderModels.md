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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `ProviderModels.build` uses `LlmService`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `ProviderModels.tune` uses `LlmOptions`.

## Training

1. What is `ProviderModels` responsible for?
2. Which methods does `ProviderModels` expose?
3. Which classes implement `ProviderModels`?

### Answers

1. Builds Embabel `LlmService`s for one provider, from the factory's model settings.
2. `provider`, `build`, `check`, `tune`.
3. `AnthropicModels`, `ModelJarsModels`, `OllamaModels`, `OpenAiModels`.
