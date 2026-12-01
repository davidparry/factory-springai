# ModelLimitsSource

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsSource.java).

## The type

Asks one provider what it reports about a model: its window and output limit, its capabilities, the id its name resolves to and the build it serves. `ModelLimitsVerifier` compares the answer with the model's profile; a bean of this type replaces the source its provider's `ProviderSupport` offers.

Public surface:

- `ModelProvider provider()`: The provider this source asks.
- `Optional<DiscoveredLimits> discover(String model)`: What the provider reports about `model`; empty when it publishes nothing about it, and throws when the provider cannot be reached or has no model by that name.

Implemented by [AnthropicLimitsSource](AnthropicLimitsSource.md), [ModelJarsLimitsSource](../modeljars/ModelJarsLimitsSource.md) and [OllamaLimitsSource](OllamaLimitsSource.md).

## Training

1. What is `ModelLimitsSource` responsible for?
2. Which methods does `ModelLimitsSource` expose?
3. Which classes implement `ModelLimitsSource`?

### Answers

1. Asks one provider what it reports about a model: its window and output limit, its capabilities, the id its name resolves to and the build it serves.
2. `provider`, `discover`.
3. `AnthropicLimitsSource`, `ModelJarsLimitsSource`, `OllamaLimitsSource`.
