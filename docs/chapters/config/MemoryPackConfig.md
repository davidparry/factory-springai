# MemoryPackConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryPackConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryPackConfig.java).

## The type

The `MemoryComposer` that builds each agent call's memory pack, what the call's attempt keeps of it, and which agents' prompts hold what their packs' staged blocks offer.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(ComposeProperties.class)`.

Beans:

- `MemoryComposer memoryComposer(LongTermMemory longTerm, ObjectProvider<CandidateSource> sources, boolean manifests, ComposeProperties compose, ClasspathAgentPackLoader packs)`: What each call's memory is drawn from: the board, then long-term facts, then any `CandidateSource` a module adds as a bean, in bean order.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. MemoryPackConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MemoryPackConfig uses `EnableConfigurationProperties` in this file.

## Training

1. What is `MemoryPackConfig` responsible for?
2. Which beans does `MemoryPackConfig` define?
3. What does the test `onlyTheAgentsTheSettingNamesSeeWhatAStagedBlockOffers` cover?

### Answers

1. The `MemoryComposer` that builds each agent call's memory pack, what the call's attempt keeps of it, and which agents' prompts hold what their packs' staged blocks offer.
2. `memoryComposer`.
3. `onlyTheAgentsTheSettingNamesSeeWhatAStagedBlockOffers` in [factory-core/src/test/java/com/davidparry/factory/config/MemoryPackConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/MemoryPackConfigTest.java): A staged block's memory reaches the prompts of the agents the setting names, and only theirs. Other tests in that file: `withoutTheSettingAnAttemptKeepsNothingOfItsPack`, `withTheSettingAnAttemptNamesItsPacksManifest`, `aSourceAModuleAddsAsABeanIsAskedForItsCandidates`, `aSettingThatNamesNoAgentPackStopsTheFactory`.
