# DiscoveredLimits

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/DiscoveredLimits.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/DiscoveredLimits.java).

## The type

What a provider reports about one model, which the limits check compares with the model's profile. A `null` limit is one the provider does not publish; capabilities are named as the `ModelLimitsSource` reports them, such as Ollama's `tools` and `thinking`. `id` is the model id the provider resolved the name to, and `digest` the build it serves as `sha256:<hex>`; each is `null` where the provider reports none.

Public surface:

- `DiscoveredLimits(Integer contextWindow, Integer maxOutputTokens, Set<String> capabilities, String id, String digest)`
- `DiscoveredLimits(Integer contextWindow, Integer maxOutputTokens, Set<String> capabilities)`

## Training

1. What is `DiscoveredLimits` responsible for?
2. How is a `DiscoveredLimits` constructed?
3. Which project types use `DiscoveredLimits`?

### Answers

1. What a provider reports about one model, which the limits check compares with the model's profile.
2. `DiscoveredLimits(Integer contextWindow, Integer maxOutputTokens, Set<String> capabilities, String id, String digest)`
3. [AnthropicLimitsSource](AnthropicLimitsSource.md), [ModelJarsLimitsSource](../modeljars/ModelJarsLimitsSource.md), [ModelLimitsSource](ModelLimitsSource.md), [ModelLimitsVerifier](ModelLimitsVerifier.md) and [OllamaLimitsSource](OllamaLimitsSource.md).
