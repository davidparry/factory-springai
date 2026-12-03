# PromptCache

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/PromptCache.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/PromptCache.java).

## The type

What an Anthropic model caches of a call: nothing, the tools and the system prompt, or the whole conversation, which suits an agent that calls tools and sends a growing conversation again and again. Other providers cache by themselves and take no setting.

Public surface:

- `OFF`
- `SYSTEM`
- `CONVERSATION`

## Training

1. What is `PromptCache` responsible for?
2. Which values does `PromptCache` have?
3. Which project types use `PromptCache`?

### Answers

1. What an Anthropic model caches of a call: nothing, the tools and the system prompt, or the whole conversation, which suits an agent that calls tools and sends a growing conversation again and again.
2. `OFF`, `SYSTEM`, `CONVERSATION`.
3. [AnthropicModels](AnthropicModels.md), [ModelSettings](ModelSettings.md) and [ModelsProperties](../../config/ModelsProperties.md).
