# PromptCache

Package `com.davidparry.factory.domain.model`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/model/PromptCache.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/model/PromptCache.java).

## The type

What a provider keeps of each prompt for the calls that follow, so they read that part from its cache instead of afresh. Writing a part to the cache costs more than reading it fresh and reading it back far less, so caching pays only when calls repeat a long prefix before the cache expires.

Public surface:

- `OFF`
- `SYSTEM`: The tool definitions and the system prompt, which every call of an agent repeats.
- `CONVERSATION`: Those and the conversation so far, which a tool loop sends again on every round.

## Training

1. What is `PromptCache` responsible for?
2. Which values does `PromptCache` have?
3. Which project types use `PromptCache`?

### Answers

1. What a provider keeps of each prompt for the calls that follow, so they read that part from its cache instead of afresh.
2. `OFF`, `SYSTEM`, `CONVERSATION`.
3. [ClasspathAgentPackLoader](../../adapter/agent/ClasspathAgentPackLoader.md), [GuardedChatClientFactory](../../adapter/llm/GuardedChatClientFactory.md), [LlmOptions](../agent/LlmOptions.md), [ModelSettings](../../adapter/llm/ModelSettings.md), [ModelsProperties](../../config/ModelsProperties.md) and [ResolvedModel](../../adapter/llm/ResolvedModel.md).
