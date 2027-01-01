# AssuranceConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/AssuranceConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/AssuranceConfig.java).

## The type

Judging and security review. `factory.assurance.enabled` turns both on; with it off, runs keep the route they had and no output is judged.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(SecurityReviewProperties.class)`.

Nested interface `AssuranceConfig.ClasspathAgentPacks`: The loaded packs.

- `List<AgentPack> load()`

Beans:

- `FindingStore findingStore(MemoryStore memory, MemoryCodec codec)`
- `Lessons lessons(FindingStore findings)`
- `CandidateSource findingCandidates(FindingStore findings, PromptScreen screen)`: Open findings for the agents that plan and build, capped and screened by the prompt screen.
- `AssuranceListener assuranceListener(ObjectProvider<MeterRegistry> meters)`
- `Assurance assurance(AgentCatalog catalog, MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener, SecurityScanner scanner, ClasspathAgentPacks packs, SecurityReviewProperties review, boolean enabled)`
- `org.springframework.beans.factory.SmartInitializingSingleton assuranceGate(PackAgentFactory factory, ResourcePatternResolver resources, JsonMapper json, AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener, boolean enabled, int rounds, long budget)`: The gate the agents judge through, installed when assurance is on.
- `ClasspathAgentPacks classpathAgentPacks(com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader loader)`: The packs, loaded once for the permissions and the finding scope.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AssuranceConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. AssuranceConfig uses `EnableConfigurationProperties` in this file.
- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. AssuranceConfig uses `MeterRegistry` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. AssuranceConfig uses `JsonMapper` in this file.

## Training

1. What is `AssuranceConfig` responsible for?
2. Which beans does `AssuranceConfig` define?
3. What does the test `assuranceOffLeavesANewRunUnmarkedAndReviewsNothing` cover?

### Answers

1. Judging and security review.
2. `findingStore`, `lessons`, `findingCandidates`, `assuranceListener`, `assurance`, `assuranceGate`, `classpathAgentPacks`.
3. `assuranceOffLeavesANewRunUnmarkedAndReviewsNothing` in [factory-core/src/test/java/com/davidparry/factory/config/AssuranceConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/AssuranceConfigTest.java) is the first test of `AssuranceConfig`. It exercises the behavior named by that method: assurance off leaves a new run unmarked and reviews nothing. Other tests in that file: `assuranceOnMarksANewRun`, `autoApproveIsOnOnlyWhenSpringAndThePackBothAllowIt`, `theJudgeGateIsInstalledOnlyWhileAssuranceIsOn`, `withoutAMeterRegistryTheListenerRecordsNothing`, `theListenerCountsEachJudgmentReviewAndViolation`, `findingsAreOfferedFromTheBoardTheStoreKeeps`, `theJudgeGateIsInstalledWhileAssuranceIsOn`, `aRejectedJudgmentIsCounted`.
