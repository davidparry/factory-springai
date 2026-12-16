# RunConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java).

## The type

Runs: how a step's failures are classified and retried, what a run may spend, the `RunDriver` that drives the run, and the memory contexts a run reads and adds to.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class })`.

Beans:

- `FailureClassifier failureClassifier(Providers providers)`
- `Sleeper sleeper()`
- `StepRunner stepRunner(FailureClassifier classifier, RunProperties properties, Clock clock, Sleeper sleeper)`
- `RunMemory contextRunMemory(ContextRepository contexts, Clock clock, RunProperties properties)`: Copies each memory context onto a run's board at its first start, and adds the entries of the `factory.runs.promote-slices` slices to every context when the run completes.
- `KillSwitch killSwitch(GovernanceProperties governance)`: This process's kill switch, engaged at startup when `factory.governance.kill-switch` is set.
- `BoardPassLocks passLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, RunProperties properties)`: One pass of a work at a time, across every instance that shares the board store, each holding the work's turn for `factory.runs.lease` between renewals.
- `RunDriver runDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunProperties properties, Clock clock, ObjectProvider<RunObserver> observers, ObjectProvider<RunMemory> memories, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate, FolderRequirements requirements, SessionRepositories repositories, PassLocks passLocks, String sandbox)`: The `GraphRunDriver`: readiness first, with clarification rounds until the requirements are ready, then design and traceability, on a Spring AI Agent graph that keeps its checkpoints on the board.
- `WorkflowView workflowView(MemoryStore memory, MemoryCodec codec, RunProperties properties)`: The same graph, read-only, so the admin API can show where a run is without driving it.
- `FolderRequirements requirements(AdmissionGates gates, ContextLocks locks, Clock clock, String directory, String project)`: The requirements file and the long-term record of every accepted requirement.
- `ScreenOverride screenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs, Clock clock)`: A reviewer's allowance of texts the screen refused, then one more pass of the run.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RunConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunConfig uses `EnableConfigurationProperties` in this file.

## Training

1. What is `RunConfig` responsible for?
2. Which beans does `RunConfig` define?
3. Which project types use `RunConfig`?

### Answers

1. Runs: how a step's failures are classified and retried, what a run may spend, the `RunDriver` that drives the run, and the memory contexts a run reads and adds to.
2. `failureClassifier`, `sleeper`, `stepRunner`, `contextRunMemory`, `killSwitch`, `passLocks`, `runDriver`, `workflowView`, `requirements`, `screenOverride`.
3. [MemoryConfig](MemoryConfig.md).
