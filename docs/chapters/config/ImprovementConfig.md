# ImprovementConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/ImprovementConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ImprovementConfig.java).

## The type

The replay of finished passes, recorded from Embabel's events, and the worker that judges them off the factory's thread with the `factory-improvement` agent. The in-memory store is used unless `factory.improvement.backend` names another one.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(ImprovementProperties.class)`.

Beans:

- `ImprovementStore improvementStore()` when `@ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "memory")`
- `ImprovementSignal improvementSignal()`
- `ReplayRecorder replayRecorder(ImprovementStore store, ImprovementSignal signal, RunStates states, JsonMapper json, Clock clock, ObjectProvider<MeterRegistry> meters, AgentPacks packs)`: Records each pass of a run from Embabel's events, the tool calls its steps make and the screen's decisions, and leaves it pending for the worker when the run waits or ends.
- `ImprovementSteps improvementSteps(ImprovementStore store)`
- `ImprovementWorkflow improvementWorkflow(AgentPlatform platform)`
- `ImprovementWorker.ChangePublisher changePublisher(ImprovementProperties properties, SecretSource secrets, JsonMapper json)`
- `LocalChanges localChanges(ImprovementProperties properties)`: The repository the process was started in.
- `ApplicationRunner localChangeBackfill(ImprovementStore store, LocalChanges local, ImprovementProperties properties)`: Fills a local branch and a diff onto judgments stored before this step existed.
- `ImprovementWorker improvementWorker(ImprovementStore store, ImprovementWorkflow workflow, ImprovementWorker.ChangePublisher publisher, LocalChanges local, ImprovementSignal signal, Clock clock, ImprovementProperties properties)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ImprovementConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ImprovementConfig uses `ApplicationRunner` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. ImprovementConfig uses `JsonMapper` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. ImprovementConfig uses `MeterRegistry` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. ImprovementConfig uses `AgentPlatform` in this file.

## Training

1. What is `ImprovementConfig` responsible for?
2. Which beans does `ImprovementConfig` define?
3. What does the `replayRecorder` bean of `ImprovementConfig` take?

### Answers

1. The replay of finished passes, recorded from Embabel's events, and the worker that judges them off the factory's thread with the `factory-improvement` agent.
2. `improvementStore`, `improvementSignal`, `replayRecorder`, `improvementSteps`, `improvementWorkflow`, `changePublisher`, `localChanges`, `localChangeBackfill`, `improvementWorker`.
3. `replayRecorder` takes `store` (`ImprovementStore`), `signal` (`ImprovementSignal`), `states` (`RunStates`), `json` (`JsonMapper`), `clock` (`Clock`), `meters` (`ObjectProvider<MeterRegistry>`) and `packs` (`AgentPacks`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/ImprovementConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/ImprovementConfig.java).
