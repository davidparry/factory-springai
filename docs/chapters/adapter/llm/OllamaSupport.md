# OllamaSupport

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaSupport.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaSupport.java).

## The type

Models served by Ollama: `num_ctx`, `seed` and `think` on each request, tags pinned to a build, the error Ollama answers for a prompt that does not fit, limits from `/api/show`, and its done reasons. Ollama can drop the start of an overflowing prompt without an error, so the prompt counts its replies report are checked.

Public surface:

- `OllamaSupport(OllamaChatModel model, OllamaApi api)`: Either is `null` when the starter configured none.
- `ModelProvider provider()`
- `Optional<ChatModel> chatModel()`
- `ChatOptions.Builder<?> options(ResolvedModel resolved)`
- `Set<String> keys()`
- `void requireServable(ModelSettings.Merged merged, ModelProfile profile)`: An Ollama tag is a pointer its registry can move to another build, so the model is named by an explicit tag and its profile pins the build that tag has to serve.
- `boolean contextFull(String body)`
- `Optional<ModelLimitsSource> limitsSource()`
- `List<String> missingCapabilities(ResolvedModel model, Set<String> capabilities)`
- `boolean cutsLongPrompts()`
- `boolean cachesByItself()`: Ollama reuses the start of the last prompt it evaluated for as long as the model stays loaded.
- `FinishReasons finishReasons()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. `OllamaSupport.chatModel` uses `ChatModel`.
- **Spring AI `ChatOptions`.** Per-call options such as temperature, the model name, and provider-specific settings. `OllamaSupport.options` uses `ChatOptions`.
- **Spring AI Ollama client.** OllamaChatModel, OllamaApi, OllamaChatOptions, and ThinkOption are a local Ollama model, its show and tags API, and the think switch. The `OllamaSupport` constructor takes `OllamaChatModel`.

## Training

1. What is `OllamaSupport` responsible for?
2. Which methods does `OllamaSupport` expose?
3. Which project types use `OllamaSupport`?

### Answers

1. Models served by Ollama: `num_ctx`, `seed` and `think` on each request, tags pinned to a build, the error Ollama answers for a prompt that does not fit, limits from `/api/show`, and its done reasons.
2. `provider`, `chatModel`, `options`, `keys`, `requireServable`, `contextFull`, `limitsSource`, `missingCapabilities`, `cutsLongPrompts`, `cachesByItself`, `finishReasons`.
3. [ProviderConfig](../../config/ProviderConfig.md).
