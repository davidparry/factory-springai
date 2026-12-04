# RunConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java).

## The type

Runs: how a step's failures are classified and retried, what a run may spend, the `RunDriver` that drives the run, the `RunPolicy` the coordinator picks each next step with, and the memory contexts a run reads and adds to.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class })`.

Beans:

- `FailureClassifier failureClassifier(Providers providers)`
- `Sleeper sleeper()`
- `StepRunner stepRunner(FailureClassifier classifier, RunProperties properties, Clock clock, Sleeper sleeper)`
- `RunMemory contextRunMemory(ContextRepository contexts, Clock clock, RunProperties properties)`: Copies each memory context onto a run's board at its first start, and adds the entries of the `factory.runs.promote-slices` slices to every context when the run completes.
- `RunPolicy runPolicy()`: Readiness first, with clarification rounds until the requirements are ready, then design and traceability.
- `KillSwitch killSwitch(GovernanceProperties governance)`: This process's kill switch, engaged at startup when `factory.governance.kill-switch` is set.
- `RunDriver runDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunPolicy policy, RunProperties properties, Clock clock, ObjectProvider<RunObserver> observers, ObjectProvider<RunMemory> memories, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate)`: The `RunCoordinator`, or with `factory.runs.engine: graph` the `GraphRunDriver`, which walks the same pass on a Spring AI Agent graph and keeps its checkpoints on the board.
- `ScreenOverride screenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs)`: A reviewer's allowance of texts the screen refused, then one more pass of the run.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RunConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunConfig uses `EnableConfigurationProperties` in this file.

## Training

1. What is `RunConfig` responsible for?
2. Which beans does `RunConfig` define?
3. What does the test `theCoordinatorDrivesARunUnlessTheGraphEngineIsPicked` cover?

### Answers

1. Runs: how a step's failures are classified and retried, what a run may spend, the `RunDriver` that drives the run, the `RunPolicy` the coordinator picks each next step with, and the memory contexts a run reads and adds to.
2. `failureClassifier`, `sleeper`, `stepRunner`, `contextRunMemory`, `runPolicy`, `killSwitch`, `runDriver`, `screenOverride`.
3. `theCoordinatorDrivesARunUnlessTheGraphEngineIsPicked` in [factory-core/src/test/java/com/davidparry/factory/config/RunConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/RunConfigTest.java) is the first test of `RunConfig`. It exercises the behavior named by that method: the coordinator drives a run unless the graph engine is picked.
