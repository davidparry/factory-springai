# AnthropicLimitsSource

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/AnthropicLimitsSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/AnthropicLimitsSource.java).

## The type

Reads `max_input_tokens`, `max_tokens`, capabilities and the resolved `id` from Anthropic's Models API, which answers an alias with the snapshot it points at.

Public surface:

- `AnthropicLimitsSource(AnthropicClient client)`
- `ModelProvider provider()`
- `Optional<DiscoveredLimits> discover(String model)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Anthropic Java SDK.** The Anthropic client under Spring AI's Claude model. AnthropicSupport classifies its errors, reads a refused call's retry-after and rate-limit headers for the wait before a retry, sets effort on each request, and splits a reply's usage into input, cache-read, and five-minute and hour-long cache-write tokens; AnthropicLimitsSource asks it what a model can hold and do. The `AnthropicLimitsSource` constructor takes `AnthropicClient`.

## Training

1. What is `AnthropicLimitsSource` responsible for?
2. Which methods does `AnthropicLimitsSource` expose?
3. What does the test `anAliasResolvesToItsSnapshotWithItsLimitsAndCapabilities` cover?

### Answers

1. Reads `max_input_tokens`, `max_tokens`, capabilities and the resolved `id` from Anthropic's Models API, which answers an alias with the snapshot it points at.
2. `provider`, `discover`.
3. `anAliasResolvesToItsSnapshotWithItsLimitsAndCapabilities` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/AnthropicLimitsSourceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/AnthropicLimitsSourceTest.java) is the first test of `AnthropicLimitsSource`. It exercises the behavior named by that method: an alias resolves to its snapshot with its limits and capabilities. Other tests in that file: `aCapabilityTheReplyLeavesOutIsUnknownAndAHugeLimitIsCapped`, `aReplyWithoutLimitsOrCapabilitiesDiscoversOnlyTheId`.
