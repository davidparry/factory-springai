# OllamaLimitsSource

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaLimitsSource.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OllamaLimitsSource.java).

## The type

Reads `<architecture>.context_length` and the capability list from Ollama's `/api/show`, and the pulled build's digest from `/api/tags`. Ollama publishes no output limit. `OllamaSupport` offers it to the limits check as Ollama's `ModelLimitsSource`.

Public surface:

- `OllamaLimitsSource(OllamaApi api)`
- `ModelProvider provider()`
- `Optional<DiscoveredLimits> discover(String model)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Ollama client.** OllamaChatModel, OllamaApi, OllamaChatOptions, and ThinkOption are a local Ollama model, its show and tags API, and the think switch. The `OllamaLimitsSource` constructor takes `OllamaApi`.

## Training

1. What is `OllamaLimitsSource` responsible for?
2. Which methods does `OllamaLimitsSource` expose?
3. Which project types use `OllamaLimitsSource`?

### Answers

1. Reads `<architecture>.context_length` and the capability list from Ollama's `/api/show`, and the pulled build's digest from `/api/tags`.
2. `provider`, `discover`.
3. [OllamaSupport](OllamaSupport.md).
