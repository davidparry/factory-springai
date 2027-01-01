# ResolvedModel

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ResolvedModel.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ResolvedModel.java).

## The type

One model an agent can run on, with everything a call needs: the provider, the profile that bounds it, and the generation options that profile and provider accept.

Public surface:

- `ResolvedModel(ModelRole role, ModelProvider provider, String model, ModelProfile profile, int maxTokens, Double temperature, Double topP, Integer topK, Integer seed, String effort, Boolean think, PromptCache promptCache, String promptCacheTtl)`
- `ResolvedModel(ModelRole role, ModelProvider provider, String model, ModelProfile profile, int maxTokens, Double temperature, String effort)`
- `Integer numCtx()`
- `boolean caches()`: Whether a call may write its prompt to the provider's cache.
- `long worstCostMicros(long promptTokens, long outputTokens)`: The most a call of about `promptTokens` with a reply of up to `outputTokens` may cost, in micro-dollars; 0 when unpriced.
- `String key()`: `provider:model`: what cooldowns, reported headroom and limit checks are kept by.

## Training

1. What is `ResolvedModel` responsible for?
2. Which methods does `ResolvedModel` expose?
3. Which project types use `ResolvedModel`?

### Answers

1. One model an agent can run on, with everything a call needs: the provider, the profile that bounds it, and the generation options that profile and provider accept.
2. `numCtx`, `caches`, `worstCostMicros`, `key`.
3. [AnthropicSupport](AnthropicSupport.md), [CallEstimate](CallEstimate.md), [CostGuard](CostGuard.md), [GraphImprovementWorkflow](../graph/GraphImprovementWorkflow.md), [GuardedChatClientFactory](GuardedChatClientFactory.md), [ModelCandidate](../agent/ModelCandidate.md), [ModelFailover](../agent/ModelFailover.md), [ModelGate](ModelGate.md) and 10 more.
