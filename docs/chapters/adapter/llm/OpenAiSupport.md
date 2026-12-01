# OpenAiSupport

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiSupport.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiSupport.java).

## The type

OpenAI, and any OpenAI-compatible endpoint reached through `spring.ai.openai.base-url`: `max_completion_tokens` for reasoning models, OpenAI's error codes and retry headers, and its finish reasons. It takes no top-k and publishes no model limits, so its profiles are trusted as written.

Public surface:

- `OpenAiSupport(OpenAiChatModel model)`: `model` is `null` when the starter configured none.
- `ModelProvider provider()`
- `Optional<ChatModel> chatModel()`
- `ChatOptions.Builder<?> options(ResolvedModel resolved)`: Reasoning models refuse `max_tokens` and take `max_completion_tokens` instead.
- `Set<String> keys()`
- `Optional<StepFailure> classify(Throwable error)`
- `Optional<Duration> retryAfter(Throwable error)`: `retry-after-ms`, or else `retry-after`.
- `FinishReasons finishReasons()`
- `boolean cachesByItself()`: OpenAI caches every prompt over its minimum length, with no breakpoints to place.
- `PromptUsage promptUsage(Usage usage)`: OpenAI counts cache reads and writes inside the prompt.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **OpenAI Java SDK.** The OpenAI client under Spring AI's OpenAI model. OpenAiSupport reads its errors to classify a failed call and its usage details to count cache-write tokens. OpenAiSupport uses `OpenAIIoException` in this file.
- **Spring AI `Usage`.** Prompt and completion tokens the provider reported for a call. The factory records these on the attempt and in the token ledger. `OpenAiSupport.promptUsage` uses `Usage`.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. `OpenAiSupport.chatModel` uses `ChatModel`.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `OpenAiSupport.options` uses `ChatOptions`.
- **Spring AI OpenAI client.** OpenAiChatModel and OpenAiChatOptions are the OpenAI chat model and its per-call options. The `OpenAiSupport` constructor takes `OpenAiChatModel`.

## Training

1. What is `OpenAiSupport` responsible for?
2. Which methods does `OpenAiSupport` expose?
3. Which project types use `OpenAiSupport`?

### Answers

1. OpenAI, and any OpenAI-compatible endpoint reached through `spring.ai.openai.base-url`: `max_completion_tokens` for reasoning models, OpenAI's error codes and retry headers, and its finish reasons.
2. `provider`, `chatModel`, `options`, `keys`, `classify`, `retryAfter`, `finishReasons`, `cachesByItself`, `promptUsage`.
3. [ProviderConfig](../../config/ProviderConfig.md).
