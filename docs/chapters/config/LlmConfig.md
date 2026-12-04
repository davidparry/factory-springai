# LlmConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/LlmConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LlmConfig.java).

## The type

The models, as Embabel calls them: an Embabel `LlmService` per configured model, built by its provider's factory at startup and registered with Embabel, and the `FactoryRoleResolver` that answers each agent's role with the first of its models that is neither cooling down nor over budget. Anthropic and OpenAI are always configured, so a missing key fails a call and its retry moves to the next model rather than failing startup; Ollama is configured from its base URL. A model module, such as modeljars, adds its own `ProviderModels`.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(ModelsProperties.class)`.

Beans:

- `ProviderModels anthropicModels(String key, String baseUrl, ObjectProvider<ObservationRegistry> observations, ObjectProvider<RestClient.Builder> restClients)`
- `ProviderModels openAiModels(String key, String baseUrl, ObjectProvider<ObservationRegistry> observations)`
- `ProviderModels ollamaModels(String baseUrl, String keepAlive, Boolean think, ObjectProvider<RestClient.Builder> restClients, ObjectProvider<ObservationRegistry> observations)`
- `ModelCatalog modelCatalog(ModelsProperties properties)`
- `ModelServices modelServices(List<ProviderModels> providers, ModelsProperties properties)`
- `ProviderInitialization factoryModels(ModelServices services, ModelCatalog catalog, ModelsProperties properties, ConfigurableBeanFactory beans, Clock clock)`: Every configured model, built through its provider's client and registered with Embabel under its name, the way Embabel's provider starters register theirs.
- `ModelCooldowns modelCooldowns(Clock clock, ModelsProperties properties)`
- `SpendStore spendStore()` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "memory")`: Spend in this process, when `factory.spend.backend` is `memory`.
- `SpendLedger spendLedger(SpendStore store, Clock clock, ModelsProperties properties)`
- `FactoryRoleResolver factoryRoleResolver(ModelCatalog catalog, AgentPacks packs, ModelServices services, ModelCooldowns cooldowns, SpendLedger spend)`: Each pack's agent id names its pack's model role, and DICE's revision runs on the decision role.
- `TokenCountEstimator<String> tokenCountEstimator()`
- `StepModels stepModels(FactoryRoleResolver resolver, TokenCountEstimator<String> estimator)`
- `ModelEvents modelEvents(ModelCooldowns cooldowns, SpendLedger spend, AgentPacks packs)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI Ollama client.** OllamaChatModel, OllamaApi, and OllamaChatOptions are a local Ollama model, its API, and the options OllamaModels sends with each call: the window, the seed, the think switch, keep-alive, and truncate off. LlmConfig uses `OllamaApi` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. LlmConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. LlmConfig uses `EnableConfigurationProperties` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. LlmConfig uses `ObservationRegistry` in this file.
- **Embabel Claude and OpenAI models.** Embabel's model factories for Claude and for OpenAI-compatible APIs. AnthropicModels builds Claude's services with AnthropicModelFactory and turns a model's prompt-cache setting into AnthropicCachingConfig, and OpenAiModels builds OpenAI's with OpenAiCompatibleModelFactory and passes a model's reasoning effort. In `LlmConfig`: `AnthropicModelFactory` in `anthropicModels`; `OpenAiCompatibleModelFactory` in `openAiModels`.
- **Embabel model services.** An LlmService is one model Embabel can call, with its name, provider and PricingModel. ModelServices builds one for each configured model: Embabel's own for Claude and OpenAI, and a SpringAiLlmService over a Spring AI chat model for Ollama and the ModelJars models inside the JVM, whose OptionsConverter passes the context window, the seed and the think switch. Thinking sets Claude's thinking budget, and a TokenCountEstimator counts a prompt's tokens for the token guardrail. In `LlmConfig`: `LlmService` in `factoryModels`; `TokenCountEstimator` in `tokenCountEstimator` and `stepModels`.
- **Embabel model registration.** How models become known to Embabel by name. LlmConfig builds every configured model and registers each as a RegisteredModel, so Embabel lists them all, and a decision role or a ModelSelectionCriteria can name one. In `LlmConfig`: `ProviderInitialization` and `RegisteredModel` in `factoryModels`.

## Training

1. What is `LlmConfig` responsible for?
2. Which beans does `LlmConfig` define?
3. What does the `ollamaModels` bean of `LlmConfig` take?
4. Which Embabel pieces does `LlmConfig` use, and where?

### Answers

1. The models, as Embabel calls them: an Embabel `LlmService` per configured model, built by its provider's factory at startup and registered with Embabel, and the `FactoryRoleResolver` that answers each agent's role with the first of its models that is neither cooling down nor over budget.
2. `anthropicModels`, `openAiModels`, `ollamaModels`, `modelCatalog`, `modelServices`, `factoryModels`, `modelCooldowns`, `spendStore`, `spendLedger`, `factoryRoleResolver`, `tokenCountEstimator`, `stepModels`, `modelEvents`.
3. `ollamaModels` takes `baseUrl` (`String`), `keepAlive` (`String`), `think` (`Boolean`), `restClients` (`ObjectProvider<RestClient.Builder>`) and `observations` (`ObjectProvider<ObservationRegistry>`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/LlmConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LlmConfig.java).
4. Embabel Claude and OpenAI models: `AnthropicModelFactory` in `anthropicModels`; `OpenAiCompatibleModelFactory` in `openAiModels`. Embabel model services: `LlmService` in `factoryModels`; `TokenCountEstimator` in `tokenCountEstimator` and `stepModels`. Embabel model registration: `ProviderInitialization` and `RegisteredModel` in `factoryModels`.
