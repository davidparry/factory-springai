# MemoryConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java).

## The type

The memory the domain uses, whichever backend holds each part. The in-memory parts are declared here for each part whose backend is `memory`, and long-term memory, consolidation and board compaction are built on whichever board store, repositories and locks the selected backends supply.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(MemoryProperties.class)`.

Beans:

- `Clock clock()`
- `MemoryCodec memoryCodec(JsonMapper json)`
- `BoardEventCodec boardEventCodec(JsonMapper json)`: The one event format every `factory.memory.events.backends` publisher sends.
- `MemoryStore memoryStore(Clock clock)` when `@ConditionalOnBackend(component = BackendComponent.BOARD, value = "memory")`: The in-memory adapters, one for each memory part whose backend is `memory`; a module declares the part for its own backend.
- `ContextRepository contextRepository(MemoryProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "memory")`
- `PropositionRepository propositionRepository()` when `@ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "memory")`
- `ContextLocks contextLocks()` when `@ConditionalOnBackend(component = BackendComponent.LOCKS, value = "memory")`
- `LongTermMemory longTermMemory(PropositionRepository propositions, Clock clock, MemoryProperties properties)`
- `AdmissionPolicy gateAdmissionPolicy(MemoryProperties properties)` when `@ConditionalOnBooleanProperty(name = KNOWLEDGE, havingValue = false, matchIfMissing = true)`: Decides what becomes of each proposal from what its context already holds, by DICE's gates, unless `factory.memory.v2.knowledge.enabled` is set.
- `AdmissionPolicy factAdmissionPolicy(MemoryProperties properties)` when `@ConditionalOnBooleanProperty(KNOWLEDGE)`: With `factory.memory.v2.knowledge.enabled`, a proposal is judged by fact key and authority.
- `MemoryAdmissionService memoryAdmissionService(PropositionRepository propositions, AdmissionPolicy policy, ContextLocks locks)`: The one way a proposal is written to long-term memory, under its context's lock.
- `Consolidator consolidationPass(PropositionRepository propositions, MemoryProperties properties)` when `@ConditionalOnBooleanProperty(name = KNOWLEDGE, havingValue = false, matchIfMissing = true)`: Folds many level-0 statements of one type into one level-1 summary, without a model.
- `Consolidator topicViewBuilder(PropositionRepository propositions, TokenEstimator estimator, MemoryProperties properties, int topicViewTokens)` when `@ConditionalOnBooleanProperty(KNOWLEDGE)`: With `factory.memory.v2.knowledge.enabled`, each type gets a topic view that names its facts within `factory.memory.v2.knowledge.topic-view-tokens`, rewritten only when they change.
- `RunMemory longTermRunMemory(PropositionRepository propositions, MemoryAdmissionService admissions, Consolidator consolidator, Clock clock, MemoryProperties properties, String requirementsProject, boolean retireVerdicts, boolean episodes, boolean jobs)`: Turns what a completed run learned into propositions in each of its contexts.
- `Compactor boardCompactor(MemoryStore memory, TokenEstimator estimator, MemoryProperties properties)` when `@ConditionalOnBooleanProperty(name = SESSION_PROJECTION, havingValue = false, matchIfMissing = true)`: Hides the oldest entries of a slice that outgrew its cap and summarises them, unless projections are on.
- `Compactor sessionProjector(MemoryStore memory, MemoryCodec codec, TokenEstimator estimator, MemoryProperties properties)` when `@ConditionalOnBooleanProperty(SESSION_PROJECTION)`: With `factory.memory.v2.session-projection.enabled`, a slice that outgrew its cap is projected in one write instead, and nothing is hidden.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MemoryConfig uses `Value` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MemoryConfig uses `ConditionalOnBooleanProperty` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. MemoryConfig uses `JsonMapper` in this file.

## Training

1. What is `MemoryConfig` responsible for?
2. Which beans does `MemoryConfig` define?
3. What does the test `readinessVerdictsBecomePropositionsUntilRetiredWhileEpisodesRecordThem` cover?

### Answers

1. The memory the domain uses, whichever backend holds each part.
2. `clock`, `memoryCodec`, `boardEventCodec`, `memoryStore`, `contextRepository`, `propositionRepository`, `contextLocks`, `longTermMemory`, `gateAdmissionPolicy`, `factAdmissionPolicy`, `memoryAdmissionService`, `consolidationPass`, `topicViewBuilder`, `longTermRunMemory`, `boardCompactor`, `sessionProjector`.
3. `readinessVerdictsBecomePropositionsUntilRetiredWhileEpisodesRecordThem` in [factory-core/src/test/java/com/davidparry/factory/config/MemoryConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/MemoryConfigTest.java): Verdicts become propositions until they are retired, which only recorded episodes may do. Other tests in that file: `theCompactorHidesEntriesUnlessSessionProjectionIsOn`, `withSessionProjectionOnTheProjectorIsTheOnlyCompactor`, `theGatesAndTheConsolidationPassDecideUnlessKnowledgeIsOn`, `withKnowledgeOnFactKeysAndAuthorityDecideAndTopicViewsReplaceSummaries`.
