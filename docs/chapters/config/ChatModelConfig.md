# ChatModelConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ChatModelConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ChatModelConfig.java).

## The type

The models and the bookkeeping around them: the provider models that auto-configured, their profiles and the checks against them, the router with its health and spend ledger, the token estimators and the context settings. It also declares the `ChatClient.Builder` that makes Spring AI's single-provider builder back off.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties({ ModelsProperties.class, ContextProperties.class })`.

Beans:

- `ChatClient.Builder chatClientBuilder(GuardedChatClientFactory factory)`: Replaces Spring AI's auto-configured builder.
- `ChatModelRegistry chatModelRegistry(Providers providers)`: Collects whichever provider models actually auto-configured.
- `ModelProfiles modelProfiles(ModelsProperties properties, ResourceLoader resourceLoader)`: The seeds in `models/profiles.yml`, overridden field by field by `factory.models.profiles`.
- `ModelStartupCheck modelStartupCheck(ModelsProperties properties, ModelProfiles profiles, GuardedChatClientFactory factory)`
- `ModelLimitsVerifier modelLimitsVerifier(GuardedChatClientFactory factory, Providers providers, ObjectProvider<ModelLimitsSource> declared, Clock clock, ObjectProvider<ModelLimitsListener> listener, FailureClassifier classifier, ModelsProperties properties)`: Asks each provider that publishes limits about a model, on that model's first call and from the health endpoint; a provider that publishes none has its profile trusted as written.
- `ModelLimitsHealthIndicator modelLimitsHealthIndicator(ModelLimitsVerifier verifier)`
- `ModelHealth modelHealth(Clock clock)`: Cooldowns and provider headroom, learned from calls; per process, like the in-memory stores.
- `TokenLedger tokenLedger()` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "memory")`: Each model's spend, and each agent's on it, for `factory.models.token-budgets`, `cost-budgets` and `agent-cost-budgets`.
- `TokenLedger sharedTokenLedger(SpendStore store)` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "!memory")`: The same ledger kept in the module's `SpendStore`, which every instance shares.
- `ModelRouter modelRouter(ModelHealth health, TokenLedger ledger, ModelsProperties properties, ModelLimitsVerifier verifier, FailureClassifier classifier, Clock clock)`: Orders each agent's models by its category's strategy, and sends a call to the next one when a model is down, rate-limited, disabled or out of budget.
- `TokenEstimator tokenEstimator()`: The one tokenizer: each model's calibrated estimator builds on it, and the board's compaction counts with it.
- `TokenEstimators tokenEstimators(TokenEstimator tokenEstimator)`: One calibrated estimator per model, shared by every agent on that model so that each call's reported usage improves the estimates of all of them.
- `ContextSettings contextSettings(ContextProperties properties)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. ChatModelConfig uses `ChatClient` in this file.
- **Spring AI `ChatModel`.** One provider's model. The factory looks up the bean for a provider and never calls the provider SDK from the domain. ChatModelConfig uses `ChatModel` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ChatModelConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ChatModelConfig uses `EnableConfigurationProperties` in this file.

## Training

1. What is `ChatModelConfig` responsible for?
2. Which beans does `ChatModelConfig` define?
3. What does the `modelLimitsVerifier` bean of `ChatModelConfig` take?

### Answers

1. The models and the bookkeeping around them: the provider models that auto-configured, their profiles and the checks against them, the router with its health and spend ledger, the token estimators and the context settings.
2. `chatClientBuilder`, `chatModelRegistry`, `modelProfiles`, `modelStartupCheck`, `modelLimitsVerifier`, `modelLimitsHealthIndicator`, `modelHealth`, `tokenLedger`, `sharedTokenLedger`, `modelRouter`, `tokenEstimator`, `tokenEstimators`, `contextSettings`.
3. `modelLimitsVerifier` takes `factory` (`GuardedChatClientFactory`), `providers` (`Providers`), `declared` (`ObjectProvider<ModelLimitsSource>`), `clock` (`Clock`), `listener` (`ObjectProvider<ModelLimitsListener>`), `classifier` (`FailureClassifier`) and `properties` (`ModelsProperties`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/ChatModelConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ChatModelConfig.java).
