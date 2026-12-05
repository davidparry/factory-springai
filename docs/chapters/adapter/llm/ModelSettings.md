# ModelSettings

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelSettings.java).

## The type

The provider, model, sampling keys and model keys one layer of model configuration sets. Every key is optional in a layer. An agent's settings merge three layers, lowest first: its category's default (`factory.models.<category>`), its pack's `llm` block, and this environment's `factory.models.agents.[id]`. A higher layer wins key by key.

Public surface:

- `ModelSettings(ModelProvider provider, String model, Double temperature, Double topP, Integer topK, Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache, String promptCacheTtl)`
- `static ModelSettings of(ModelProvider provider, String model)`
- `static ModelSettings fromPack(AgentId agent, LlmOptions llm)`: A pack's `llm` block, or `null` when it sets nothing.
- `static Merged merge(ModelRole role, List<Layer> layers)`: Merges `layers`, lowest first.

Nested record `ModelSettings.Layer`: One layer and where it lives, so `key("max-tokens")` is the configuration key to fix, such as `factory.models.agents.[design.components].max-tokens`.

- `Layer(String name, String prefix, String suffix, ModelSettings settings)`
- `static Layer category(ModelRole role, ModelSettings settings)`: `factory.models.<category>`.
- `static Layer yaml(String path, ModelSettings settings)`: A layer bound from YAML under `path`.
- `static Layer pack(AgentId agent, ModelSettings settings)`: The `llm` block of the agent's `agent.md`.
- `String key(String key)`

Nested record `ModelSettings.Merged`: Settings merged from their layers.

- `Merged(ModelRole role, ModelSettings settings, Map<String, String> sources)`
- `String keyOf(String key)`: The configuration key that set `key`, or where the category would set it.
- `Merged fallbackTo(Layer fallback)`: The same agent on a fallback model: its own sampling keys, with the fallback's provider, model and model keys.

## Training

1. What is `ModelSettings` responsible for?
2. Which methods does `ModelSettings` expose?
3. What does the test `aHigherLayerWinsKeyByKeyAndEachKeyNamesWhereItWasSet` cover?

### Answers

1. The provider, model, sampling keys and model keys one layer of model configuration sets.
2. `of`, `fromPack`, `merge`.
3. `aHigherLayerWinsKeyByKeyAndEachKeyNamesWhereItWasSet` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelSettingsTest.java) is the first test of `ModelSettings`. It exercises the behavior named by that method: a higher layer wins key by key and each key names where it was set. Other tests in that file: `anotherModelKeepsTheSamplingKeysAndDropsTheModelKeysBelowIt`, `aModelChangeOnTheSameProviderResetsModelKeysButRestatingTheModelDoesNot`, `aProviderSwitchMustNameItsModel`, `aCategoryNeedsAProviderAndAModel`, `aLayerWithoutSettingsSetsNothing`, `decisionAgentsMaySetNoSamplingKeyAtAnyLayer`, `aPackNamesItsProviderAsTextAndAnEmptyBlockAddsNoLayer`, `aFallbackRunsTheAgentsSamplingOnItsOwnModelKeys`, `theCategoryDefaultAsAFallbackBringsItsModelKeysButNotItsSampling`, `aFallbackSetsNoSamplingAndNamesItsModel`, `blankTextMeansUnset`.
