# RunConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunConfig.java).

## The type

Runs: how a step's failures are classified and retried, what a run may spend, the `RunDriver` that drives the run, and the memory contexts a run reads and adds to.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class, ApplicationsProperties.class })`.

Beans:

- `FailureClassifier failureClassifier(Providers providers)`
- `Sleeper sleeper()`
- `StepRunner stepRunner(FailureClassifier classifier, RunProperties properties, Clock clock, Sleeper sleeper)`
- `RunMemory contextRunMemory(ContextRepository contexts, ContextLocks locks, Clock clock, RunProperties properties, CopyPolicy copies)`: Copies each memory context onto a run's board at its first start, and adds the entries of the `factory.runs.promote-slices` slices to every context the run publishes to when it completes, under that context's lock.
- `CopyPolicy copyPolicy(boolean once)`: What a run copies from its contexts at its first start: each context whole, unless `factory.memory.v2.retire.context-copies` copies an entry several of them hold once.
- `KillSwitch killSwitch(GovernanceProperties governance)`: This process's kill switch, engaged at startup when `factory.governance.kill-switch` is set.
- `BoardPassLocks passLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, RunProperties properties, String sandbox)`: One pass of a work at a time, across every instance that shares the board store, each holding the work's turn for `factory.runs.lease` between renewals.
- `ApplicationSources applicationSources(ApplicationsProperties applications, String sandbox)`: Reads the tree a run names.
- `RunDriver runDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner, RunProperties properties, Clock clock, ObjectProvider<RunObserver> observers, ObjectProvider<RunMemory> memories, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate, FolderRequirements requirements, SessionRepositories repositories, PassLocks passLocks, PublicationPolicy publication, MemoryJobs jobs, ApplicationSources applications, String sandbox, com.davidparry.factory.adapter.assurance.Assurance assurance)`: The `GraphRunDriver`: readiness first, with clarification rounds until the requirements are ready, then design and traceability, on a Spring AI Agent graph that keeps its checkpoints on the board.
- `PublicationPolicy publicationPolicy(boolean requested)`: Where a run adds what it learned: every context it reads, unless `factory.memory.v2.publication.enabled` limits it to the contexts its request names.
- `MemoryJobs noMemoryJobs()` when `@ConditionalOnBooleanProperty(name = JOBS, havingValue = false, matchIfMissing = true)`: A run's end is recorded alone unless `factory.memory.v2.jobs.enabled` is set.
- `BoardMemoryJobs boardMemoryJobs(MemoryStore memory, MemoryCodec codec, Clock clock)` when `@ConditionalOnBooleanProperty(JOBS)`: With `factory.memory.v2.jobs.enabled`, each run's end is recorded with a memory job, and the run's `RunMemory` learns from the end through it.
- `MemoryJobWorker memoryJobWorker(BoardMemoryJobs jobs, ObjectProvider<RunMemory> memories, PassLocks passLocks, MemoryStore memory, MemoryCodec codec)` when `@ConditionalOnBooleanProperty(JOBS)`: Does the memory jobs, off the passes, in the same order of `RunMemory` beans a run uses.
- `WorkflowView workflowView(MemoryStore memory, MemoryCodec codec, RunProperties properties)`: The same graph, read-only, so the admin API can show where a run is without driving it.
- `FolderRequirements requirements(MemoryAdmissionService admissions, Clock clock, String directory, String project)`: The requirements file and the long-term record of every accepted requirement.
- `ScreenOverride screenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs, Clock clock)`: A reviewer's allowance of texts the screen refused, then one more pass of the run.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. RunConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunConfig uses `ConditionalOnBooleanProperty` in this file.

## Training

1. What is `RunConfig` responsible for?
2. Which beans does `RunConfig` define?
3. What does the test `aRunPublishesToEveryContextItReadsAndRecordsItsEndAloneUnlessTheFlagsAreSet` cover?

### Answers

1. Runs: how a step's failures are classified and retried, what a run may spend, the `RunDriver` that drives the run, and the memory contexts a run reads and adds to.
2. `failureClassifier`, `sleeper`, `stepRunner`, `contextRunMemory`, `copyPolicy`, `killSwitch`, `passLocks`, `applicationSources`, `runDriver`, `publicationPolicy`, `noMemoryJobs`, `boardMemoryJobs`, `memoryJobWorker`, `workflowView`, `requirements`, `screenOverride`.
3. `aRunPublishesToEveryContextItReadsAndRecordsItsEndAloneUnlessTheFlagsAreSet` in [factory-core/src/test/java/com/davidparry/factory/config/RunConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/RunConfigTest.java) is the first test of `RunConfig`. It exercises the behavior named by that method: a run publishes to every context it reads and records its end alone unless the flags are set. Other tests in that file: `aRunCopiesEachContextWholeUnlessTheFlagCopiesAnEntryTheyShareOnce`, `withTheFlagsSetARunPublishesWhereItAsksAndEachEndLeavesAJobThatAWorkerDoes`, `aRunReadsAnApplicationThroughTheConfiguredSources`.
