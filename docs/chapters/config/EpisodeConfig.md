# EpisodeConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/EpisodeConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/EpisodeConfig.java).

## The type

Episodes: the scope they are kept under, the store `factory.memory.episodes.backend` names, in this process unless it names another, and, with `factory.memory.v2.episodes.enabled`, the recorder that writes one for each step of a run that ended and the candidates that offer them to each agent whose pack has an `episodes` block. The recorder learns from the run's memory job, so it records nothing without `factory.memory.v2.jobs.enabled`. A staged block's episodes reach only the prompts of the agents `factory.memory.v2.compose.agents` names.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `MemoryScope memoryScope(String tenant, String factory, String project)`: Whose memory this instance keeps: the tenant and factory configured, and the requirements' project.
- `EpisodeRepository episodeRepository()` when `@ConditionalOnBackend(component = BackendComponent.EPISODES, value = "memory")`
- `RunMemory episodeRecorder(EpisodeRepository episodes, MemoryScope scope, ClasspathAgentPackLoader packs)` when `@ConditionalOnBooleanProperty(EPISODES)`: Records each finished run's episodes after its contexts and long-term memory have learned from it.
- `CandidateSource episodeCandidates(EpisodeRepository episodes, MemoryScope scope)` when `@ConditionalOnBooleanProperty(EPISODES)`: Offers each agent whose pack reads episodes the ones the selector picks from its partition.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. EpisodeConfig uses `Value` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. EpisodeConfig uses `ConditionalOnBooleanProperty` in this file.

## Training

1. What is `EpisodeConfig` responsible for?
2. Which beans does `EpisodeConfig` define?
3. What does the test `episodesAreKeptInThisProcessAndNoneIsRecordedUnlessTheFlagIsSet` cover?

### Answers

1. Episodes: the scope they are kept under, the store `factory.memory.episodes.backend` names, in this process unless it names another, and, with `factory.memory.v2.episodes.enabled`, the recorder that writes one for each step of a run that ended and the candidates that offer them to each agent whose pack has an `episodes` block.
2. `memoryScope`, `episodeRepository`, `episodeRecorder`, `episodeCandidates`.
3. `episodesAreKeptInThisProcessAndNoneIsRecordedUnlessTheFlagIsSet` in [factory-core/src/test/java/com/davidparry/factory/config/EpisodeConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/EpisodeConfigTest.java) is the first test of `EpisodeConfig`. It exercises the behavior named by that method: episodes are kept in this process and none is recorded unless the flag is set. Other tests in that file: `withTheFlagSetEachRunsEndIsRecordedUnderTheConfiguredScopeAndItsEpisodesAreOffered`, `episodesKeptByAnotherBackendAreNotKeptInThisProcess`, `eachAgentIsOnItsPacksContractVersionAndAnAgentWithNoPackOnTheFirst`.
