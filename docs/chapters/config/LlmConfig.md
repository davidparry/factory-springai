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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. LlmConfig uses `AnthropicModelFactory` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. LlmConfig uses `ProviderInitialization` in this file.

## Training

1. What is `LlmConfig` responsible for?
2. Which beans does `LlmConfig` define?
3. What does the `ollamaModels` bean of `LlmConfig` take?

### Answers

1. The models, as Embabel calls them: an Embabel `LlmService` per configured model, built by its provider's factory at startup and registered with Embabel, and the `FactoryRoleResolver` that answers each agent's role with the first of its models that is neither cooling down nor over budget.
2. `anthropicModels`, `openAiModels`, `ollamaModels`, `modelCatalog`, `modelServices`, `factoryModels`, `modelCooldowns`, `spendStore`, `spendLedger`, `factoryRoleResolver`, `tokenCountEstimator`, `stepModels`, `modelEvents`.
3. `ollamaModels` takes `baseUrl` (`String`), `keepAlive` (`String`), `think` (`Boolean`), `restClients` (`ObjectProvider<RestClient.Builder>`) and `observations` (`ObjectProvider<ObservationRegistry>`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/LlmConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/LlmConfig.java).
