# OpenAiSupport

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiSupport.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiSupport.java).

## The type

OpenAI, and any OpenAI-compatible endpoint reached through `spring.ai.openai.base-url`. The shipped client is the Responses API, which is the only OpenAI surface that combines reasoning with tool calls on `gpt-6.1-sol`. Chat Completions stays available for an endpoint that speaks only that API: reasoning models then take `max_completion_tokens`, and a seed is sent. Both surfaces report OpenAI's error codes and retry headers. Neither takes top-k, and neither publishes model limits, so profiles are trusted as written.

Public surface:

- `OpenAiSupport(ChatModel model)`: `model` is `null` when the starter configured none; options then follow the Responses API.
- `ModelProvider provider()`
- `Optional<ChatModel> chatModel()`
- `ChatOptions.Builder<?> options(ResolvedModel resolved)`: The Responses API takes `max_output_tokens`.
- `Set<String> keys()`
- `Optional<StepFailure> classify(Throwable error)`
- `Optional<Duration> retryAfter(Throwable error)`: `retry-after-ms`, or else `retry-after`.
- `boolean cachesByItself()`: OpenAI caches every prompt over its minimum length, with no breakpoints to place.
- `PromptUsage promptUsage(Usage usage)`: OpenAI counts cache reads and writes inside the prompt.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **OpenAI Java SDK.** The OpenAI client under Spring AI's OpenAI model. The shipped surface is the Responses API. OpenAiSupport reads its errors to classify a failed call and its usage details to count cache-write tokens. Chat Completions remains the fallback for an endpoint that speaks only that API. OpenAiSupport uses `OpenAIIoException` in this file.
- **Spring AI `Usage`.** Prompt and completion tokens the provider reported for a call. The factory records these on the attempt and in the token ledger. `OpenAiSupport.promptUsage` uses `Usage`.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. The `OpenAiSupport` constructor takes `ChatModel`.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `OpenAiSupport.options` uses `ChatOptions`.
- **Spring AI OpenAI client.** OpenAiResponsesChatModel is the shipped OpenAI client. OpenAiChatModel is the Chat Completions fallback. Their options are OpenAiResponsesChatOptions and OpenAiChatOptions. ProviderConfig prefers the Responses model when both are configured. OpenAiSupport uses `OpenAiChatModel` in this file.

## Training

1. What is `OpenAiSupport` responsible for?
2. Which methods does `OpenAiSupport` expose?
3. What does the test `withNoChatModelTheShippedResponsesApiTakesMaxOutputTokensAndNoSeed` cover?

### Answers

1. OpenAI, and any OpenAI-compatible endpoint reached through `spring.ai.openai.base-url`.
2. `provider`, `chatModel`, `options`, `keys`, `classify`, `retryAfter`, `cachesByItself`, `promptUsage`.
3. `withNoChatModelTheShippedResponsesApiTakesMaxOutputTokensAndNoSeed` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/OpenAiSupportTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/OpenAiSupportTest.java) is the first test of `OpenAiSupport`. It exercises the behavior named by that method: with no chat model the shipped responses api takes max output tokens and no seed. Other tests in that file: `chatCompletionsStillSendsMaxCompletionTokensForAReasoningModelAndKeepsASeed`.
