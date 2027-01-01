# ObservabilityConfig

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/ObservabilityConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/ObservabilityConfig.java).

## The type

The factory's meters and observations: the listeners that meter the board, model limits, agent calls, runs and notices to people, the index of works waiting for answers that a gauge counts, the observer that traces each pass of a run, its steps and its model calls on the context's `ObservationRegistry` or a no-op one, a registry filter that drops any application meter with a tag key outside `AppMeters.ALLOWED_TAG_KEYS`, and the `application` and `cloud` tags on every meter.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `MeterFilter denyHighCardinalityAppTags()`
- `MeteredMemoryListener meteredMemoryListener(MeterRegistry registry)`
- `MeteredModelLimitsListener meteredModelLimitsListener(MeterRegistry registry)`
- `MeteredWorkflowObserver meteredWorkflowObserver(MeterRegistry registry)`
- `MeteredNoticeListener meteredNoticeListener(MeterRegistry registry)`
- `PendingEvaluations pendingEvaluations(MemoryStore memory, Clock clock)`: The index of works waiting for answers, kept by every run's passes and read by its gauge.
- `ObservedWorkflowObserver observedWorkflowObserver(ObjectProvider<ObservationRegistry> registry)`: Observes on the context's `ObservationRegistry`, or on a no-op one when the context has no unique registry.
- `MeterRegistryCustomizer<MeterRegistry> commonTags(String application, String cloud)`: Tags every meter with `application` from `spring.application.name` and `cloud` from `factory.cloud`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. ObservabilityConfig uses `MeterRegistry` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ObservabilityConfig uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ObservabilityConfig uses `MeterRegistryCustomizer` in this file.

## Training

1. What is `ObservabilityConfig` responsible for?
2. Which beans does `ObservabilityConfig` define?
3. What does the test `aContextWithoutAnObservationRegistryObservesOnANoOpOne` cover?

### Answers

1. The factory's meters and observations: the listeners that meter the board, model limits, agent calls, runs and notices to people, the index of works waiting for answers that a gauge counts, the observer that traces each pass of a run, its steps and its model calls on the context's `ObservationRegistry` or a no-op one, a registry filter that drops any application meter with a tag key outside `AppMeters.ALLOWED_TAG_KEYS`, and the `application` and `cloud` tags on every meter.
2. `denyHighCardinalityAppTags`, `meteredMemoryListener`, `meteredModelLimitsListener`, `meteredWorkflowObserver`, `meteredNoticeListener`, `pendingEvaluations`, `observedWorkflowObserver`, `commonTags`.
3. `aContextWithoutAnObservationRegistryObservesOnANoOpOne` in [factory-core/src/test/java/com/davidparry/factory/observability/ObservabilityConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/ObservabilityConfigTest.java) is the first test of `ObservabilityConfig`. It exercises the behavior named by that method: a context without an observation registry observes on a no op one. Other tests in that file: `everyMeterBeanIsBuiltFromTheRegistry`.
