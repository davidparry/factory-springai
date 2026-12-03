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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `AnthropicModels` constructor takes `AnthropicModelFactory`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `AnthropicModels.tune` uses `LlmOptions`.

## Training

1. What is `AnthropicModels` responsible for?
2. Which methods does `AnthropicModels` expose?
3. What does the test `anEffortThatLeavesNothingOfMaxTokensIsRefused` cover?

### Answers

1. Claude models through Embabel's `AnthropicModelFactory`.
2. `provider`, `build`, `tune`.
3. `anEffortThatLeavesNothingOfMaxTokensIsRefused` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/AnthropicModelsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/AnthropicModelsTest.java) is the first test of `AnthropicModels`. It exercises the behavior named by that method: an effort that leaves nothing of max tokens is refused. Other tests in that file: `effortThinksForItsBudgetAndTheConversationCacheKeepsEveryMessageForAnHour`, `theSystemCacheKeepsTheDefaultLifetime`, `withoutEffortOrCacheTheOptionsAreUnchanged`.
