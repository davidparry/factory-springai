# CanaryConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/CanaryConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/CanaryConfig.java).

## The type

The readiness canary and what it hears from the factory's agent calls. Both always exist; the canary's thread starts only with `factory.canary.enabled`, which the application's configuration sets everywhere but the local profile, because each check spends tokens on readiness's models.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(CanaryProperties.class)`.

Beans:

- `CanarySignals canarySignals(CanaryProperties properties, Clock clock)`
- `ReadinessCanary readinessCanary(PackAgentFactory factory, GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs, AgentBinding<RequirementsDocument, ReadinessVerdict> readinessBinding, ModelHealth health, CanarySignals signals, ObjectProvider<MeterRegistry> meters, JsonMapper json, CanaryProperties properties, Clock clock)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. CanaryConfig uses `MeterRegistry` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CanaryConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CanaryConfig uses `EnableConfigurationProperties` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. CanaryConfig uses `JsonMapper` in this file.

## Training

1. What is `CanaryConfig` responsible for?
2. Which beans does `CanaryConfig` define?
3. What does the test `theCanaryIsOffAndKeepsEachDefaultThatIsLeftOut` cover?

### Answers

1. The readiness canary and what it hears from the factory's agent calls.
2. `canarySignals`, `readinessCanary`.
3. `theCanaryIsOffAndKeepsEachDefaultThatIsLeftOut` in [factory-core/src/test/java/com/davidparry/factory/config/CanaryConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/CanaryConfigTest.java) is the first test of `CanaryConfig`. It exercises the behavior named by that method: the canary is off and keeps each default that is left out. Other tests in that file: `theSignalsSpikeAtTheConfiguredCount`, `theCasesAreReplayedThroughTheReadinessPack`.
