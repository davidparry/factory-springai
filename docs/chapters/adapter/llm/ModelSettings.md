# ModelSettings

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelSettings.java).

## The type

One model as configuration names it, with how to call it. Sampling keys (temperature, top-p, top-k, seed) belong to the agent and follow it onto another model; model keys (max-tokens, effort, num-ctx, think, prompt-cache, prompt-cache-ttl, max-prompt-tokens) belong to the model that set them.

Public surface:

- `ModelSettings(ModelProvider provider, String model, Double temperature, Double topP, Integer topK, Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache, String promptCacheTtl, Integer maxPromptTokens)`
- `static ModelSettings of(ModelProvider provider, String model)`: `model` on `provider`, with nothing else set.
- `ModelSettings over(ModelSettings base)`: These settings laid over `base`: what these set wins.
- `ModelSettings sampledAs(ModelSettings agent)`: These settings with the sampling keys of `agent` instead of their own.
- `boolean samples()`: Whether any sampling key is set.
- `ModelSettings requireComplete(String where)`: The provider and model, ready to call: both are set.

## Training

1. What is `ModelSettings` responsible for?
2. Which methods does `ModelSettings` expose?
3. What does the test `aHigherLayerWinsKeyByKey` cover?

### Answers

1. One model as configuration names it, with how to call it.
2. `of`, `over`, `sampledAs`, `samples`, `requireComplete`.
3. `aHigherLayerWinsKeyByKey` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelSettingsTest.java) is the first test of `ModelSettings`. It exercises the behavior named by that method: a higher layer wins key by key. Other tests in that file: `anotherModelKeepsTheSamplingKeysAndDropsTheModelKeysBelowIt`, `restatingTheModelKeepsEveryKey`, `aProviderSwitchMustNameItsModel`, `aFallbackRunsTheAgentsSamplingOnItsOwnModelKeys`, `samplingIsAnyOfTemperatureTopPTopKOrSeed`, `aRoleNeedsAProviderAndAModel`, `blankTextMeansUnsetAndEffortIsLowMediumOrHigh`.
