# ImprovementConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ImprovementConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ImprovementConfig.java).

## The type

The replay of finished passes and the worker that judges them off the factory's thread. The in-memory store is used unless `factory.improvement.backend` names another one.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(ImprovementProperties.class)`.

Nested class `ImprovementConfig.ReplayBinding`: Binds the replay to its store when the context starts.

- `ReplayBinding(ImprovementStore store)`

Beans:

- `ImprovementStore improvementStore()` when `@ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "memory")`
- `ReplayBinding replayBinding(ImprovementStore store)`: Sends later recordings to the selected store.
- `ImprovementSignal improvementSignal()`
- `RunObserver improvementRunObserver(ImprovementStore store, ImprovementSignal signal, ObjectProvider<MeterRegistry> meters)`: Outermost run observer, so the pass is open around screening and every agent call.
- `ScreenListener improvementScreen()`
- `ImprovementWorkflow improvementWorkflow(GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs, ImprovementStore store, TokenEstimators estimators, ContextSettings settings, FailureClassifier failures)`
- `ImprovementWorker.ChangePublisher changePublisher(ImprovementProperties properties, SecretSource secrets, JsonMapper json)`
- `LocalChanges localChanges(ImprovementProperties properties)`: The repository the process was started in.
- `ApplicationRunner localChangeBackfill(ImprovementStore store, LocalChanges local, ImprovementProperties properties)`: Fills a local branch and a diff onto judgments stored before this step existed.
- `ImprovementWorker improvementWorker(ImprovementStore store, ImprovementWorkflow workflow, ImprovementWorker.ChangePublisher publisher, LocalChanges local, ImprovementSignal signal, Clock clock, ImprovementProperties properties)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ImprovementConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ImprovementConfig uses `ApplicationRunner` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ImprovementConfig uses `JsonMapper` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. ImprovementConfig uses `MeterRegistry` in this file.

## Training

1. What is `ImprovementConfig` responsible for?
2. Which beans does `ImprovementConfig` define?
3. What does the test `aWorkspaceInsideTheRepositoryAndAnEmptyOrMissingOneAllReadTheRepository` cover?

### Answers

1. The replay of finished passes and the worker that judges them off the factory's thread.
2. `improvementStore`, `replayBinding`, `improvementSignal`, `improvementRunObserver`, `improvementScreen`, `improvementWorkflow`, `changePublisher`, `localChanges`, `localChangeBackfill`, `improvementWorker`.
3. `aWorkspaceInsideTheRepositoryAndAnEmptyOrMissingOneAllReadTheRepository` in [factory-core/src/test/java/com/davidparry/factory/config/ImprovementConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/ImprovementConfigTest.java) is the first test of `ImprovementConfig`. It exercises the behavior named by that method: a workspace inside the repository and an empty or missing one all read the repository.
