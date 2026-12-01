# AnthropicSupport

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/AnthropicSupport.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/AnthropicSupport.java).

## The type

Claude through the Anthropic API: effort, the prompt cache, Anthropic's error types and rate-limit headers, limits from its Models API, and its stop reasons. It takes no seed.

Public surface:

- `AnthropicSupport(AnthropicChatModel model)`: `model` is `null` when the starter configured none.
- `ModelProvider provider()`
- `Optional<ChatModel> chatModel()`
- `ChatOptions.Builder<?> options(ResolvedModel resolved)`
- `Set<String> keys()`
- `void requireServable(ModelSettings.Merged merged, ModelProfile profile)`
- `Optional<StepFailure> classify(Throwable error)`
- `Optional<Duration> retryAfter(Throwable error)`: The `retry-after` header, or else the later of the rate-limit reset times.
- `Optional<ModelLimitsSource> limitsSource()`
- `List<String> missingCapabilities(ResolvedModel model, Set<String> capabilities)`
- `FinishReasons finishReasons()`
- `PromptUsage promptUsage(Usage usage)`: Anthropic's input tokens leave out what was read from or written to the cache, so the three add up to the prompt.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Anthropic Java SDK.** The Anthropic client under Spring AI's Claude model. AnthropicSupport classifies its errors, reads a refused call's retry-after and rate-limit headers for the wait before a retry, sets effort on each request, and splits a reply's usage into input, cache-read, and five-minute and hour-long cache-write tokens; AnthropicLimitsSource asks it what a model can hold and do. AnthropicSupport uses `Headers` in this file.
- **Spring AI Anthropic client.** AnthropicChatModel, AnthropicChatOptions, AnthropicCacheOptions, AnthropicCacheStrategy, AnthropicCacheTtl, and AnthropicRateLimit are Claude, its prompt cache, and its rate-limit headers. The `AnthropicSupport` constructor takes `AnthropicChatModel`.
- **Spring AI prompt messages.** Message, AssistantMessage, ToolResponseMessage, Prompt, and MessageType are the pieces of a prompt. The token estimator measures them, including earlier tool calls and tool results, and AnthropicSupport gives every message type the same prompt-cache lifetime. AnthropicSupport uses `MessageType` in this file.
- **Spring AI `RateLimit`.** Provider headroom after a call. The router keeps it so a later call can be skipped before the provider refuses, and AnthropicSupport reads the reset times from a refused call's headers to say how long to wait. AnthropicSupport uses `RateLimit` in this file.
- **Spring AI `Usage`.** Prompt and completion tokens the provider reported for a call. The factory records these on the attempt and in the token ledger. `AnthropicSupport.promptUsage` uses `Usage`.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. `AnthropicSupport.chatModel` uses `ChatModel`.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `AnthropicSupport.options` uses `ChatOptions`.

## Training

1. What is `AnthropicSupport` responsible for?
2. Which methods does `AnthropicSupport` expose?
3. What does the test `anthropicsOwnUsageSaysWhichWritesLastAnHour` cover?

### Answers

1. Claude through the Anthropic API: effort, the prompt cache, Anthropic's error types and rate-limit headers, limits from its Models API, and its stop reasons.
2. `provider`, `chatModel`, `options`, `keys`, `requireServable`, `classify`, `retryAfter`, `limitsSource`, `missingCapabilities`, `finishReasons`, `promptUsage`.
3. `anthropicsOwnUsageSaysWhichWritesLastAnHour` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ProviderPromptUsageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ProviderPromptUsageTest.java): `AnthropicSupport` takes from the SDK's own usage how many cache writes last an hour rather than five minutes.
