# LlmOptions

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/LlmOptions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/LlmOptions.java).

## The type

What an agent pack asks of its model in its `llm` block. Every key is optional: an unset key falls back to the agent's `ModelRole` category, but naming another provider or model drops the category's model keys, such as `max-tokens`. Each environment may still override any of them. The provider stays a name here, because only the model adapter knows the providers.

Public surface:

- `LlmOptions(String provider, String model, Double temperature, Double topP, Integer topK, Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache, String promptCacheTtl)`
- `static LlmOptions none()`: Options that set no key.
- `boolean isEmpty()`: Whether no key is set; blank text counts as unset.

## Training

1. What is `LlmOptions` responsible for?
2. Which methods does `LlmOptions` expose?
3. What does the test `composeCarriesThePacksModelSettings` cover?

### Answers

1. What an agent pack asks of its model in its `llm` block.
2. `none`, `isEmpty`.
3. `composeCarriesThePacksModelSettings` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): `AgentSpec.compose` carries the pack's `LlmOptions`, and options that set only blank text are empty.
