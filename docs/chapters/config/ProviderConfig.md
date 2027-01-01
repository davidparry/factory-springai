# ProviderConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ProviderConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ProviderConfig.java).

## The type

One `ProviderSupport` per provider, over whichever chat models auto-configured. A provider whose starter configured no model keeps its support, so its errors are still read, but has no chat model or limits source.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `AnthropicSupport anthropicSupport(ObjectProvider<AnthropicChatModel> model)`
- `OpenAiSupport openAiSupport(ObjectProvider<OpenAiResponsesChatModel> responses, ObjectProvider<OpenAiChatModel> completions)`
- `OllamaSupport ollamaSupport(ObjectProvider<OllamaChatModel> model, ObjectProvider<OllamaApi> api)`
- `Providers providers(List<ProviderSupport> supports)`
- `RestClientCustomizer ollamaNoTruncation(JsonMapper json)`: Adds `"truncate": false` to Ollama chat requests, so a prompt over `num_ctx` fails the step instead of losing its oldest messages.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Anthropic client.** AnthropicChatModel, AnthropicChatOptions, AnthropicCacheOptions, AnthropicCacheStrategy, AnthropicCacheTtl, and AnthropicRateLimit are Claude, its prompt cache, and its rate-limit headers. ProviderConfig uses `AnthropicChatModel` in this file.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. ProviderConfig uses `ChatModel` in this file.
- **Spring AI Ollama client.** OllamaChatModel, OllamaApi, OllamaChatOptions, and ThinkOption are a local Ollama model, its show and tags API, and the think switch. ProviderConfig uses `OllamaChatModel` in this file.
- **Spring AI OpenAI client.** OpenAiResponsesChatModel is the shipped OpenAI client. OpenAiChatModel is the Chat Completions fallback. Their options are OpenAiResponsesChatOptions and OpenAiChatOptions. ProviderConfig prefers the Responses model when both are configured. ProviderConfig uses `OpenAiChatModel` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ProviderConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ProviderConfig uses `RestClientCustomizer` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ProviderConfig uses `JsonMapper` in this file.

## Training

1. What is `ProviderConfig` responsible for?
2. Which beans does `ProviderConfig` define?
3. What does the test `openAiPrefersTheResponsesModelAndFallsBackToChatCompletions` cover?

### Answers

1. One `ProviderSupport` per provider, over whichever chat models auto-configured.
2. `anthropicSupport`, `openAiSupport`, `ollamaSupport`, `providers`, `ollamaNoTruncation`.
3. `openAiPrefersTheResponsesModelAndFallsBackToChatCompletions` in [factory-core/src/test/java/com/davidparry/factory/config/ProviderConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ProviderConfigTest.java) is the first test of `ProviderConfig`. It exercises the behavior named by that method: open ai prefers the responses model and falls back to chat completions. Other tests in that file: `eachProviderKeepsItsSupportWhenTheStarterConfiguredAModelOrNone`.
