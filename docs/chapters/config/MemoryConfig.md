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
- `AdmissionGates admissionGates(PropositionRepository propositions, MemoryProperties properties)`: Decides what becomes of each proposal a completed run makes, from what its context already holds.
- `ConsolidationPass consolidationPass(PropositionRepository propositions, MemoryProperties properties)`: Folds many level-0 statements of one type into one level-1 summary, without a model.
- `RunMemory longTermRunMemory(PropositionRepository propositions, AdmissionGates gates, ConsolidationPass consolidation, ContextLocks locks, Clock clock, MemoryProperties properties, String requirementsProject)`: Turns what a completed run learned into propositions in each of its contexts.
- `Compactor boardCompactor(MemoryStore memory, TokenEstimator estimator, MemoryProperties properties)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MemoryConfig uses `Value` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MemoryConfig uses `EnableConfigurationProperties` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. MemoryConfig uses `JsonMapper` in this file.

## Training

1. What is `MemoryConfig` responsible for?
2. Which beans does `MemoryConfig` define?
3. What does the `longTermRunMemory` bean of `MemoryConfig` take?

### Answers

1. The memory the domain uses, whichever backend holds each part.
2. `clock`, `memoryCodec`, `boardEventCodec`, `memoryStore`, `contextRepository`, `propositionRepository`, `contextLocks`, `longTermMemory`, `admissionGates`, `consolidationPass`, `longTermRunMemory`, `boardCompactor`.
3. `longTermRunMemory` takes `propositions` (`PropositionRepository`), `gates` (`AdmissionGates`), `consolidation` (`ConsolidationPass`), `locks` (`ContextLocks`), `clock` (`Clock`), `properties` (`MemoryProperties`) and `requirementsProject` (`String`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryConfig.java).
