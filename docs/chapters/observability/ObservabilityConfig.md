# ObservabilityConfig

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/ObservabilityConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/ObservabilityConfig.java).

## The type

The factory's meters: the listener that meters runs, their steps, models and people's requests, the one that meters notices to people, a registry filter that drops any application meter with a tag key outside `AppMeters.ALLOWED_TAG_KEYS`, and the `application` and `cloud` tags on every meter. Spans for each run, action, model call and tool call are Embabel's, from its observability starter.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `MeterFilter denyHighCardinalityAppTags()`
- `FactoryMeters factoryMeters(MeterRegistry registry, RunStates states)`: The factory's meters, which hear both what its steps report and what Embabel publishes.
- `MeteredNoticeListener meteredNoticeListener(MeterRegistry registry)`
- `MeterRegistryCustomizer<MeterRegistry> commonTags(String application, String cloud)`: Tags every meter with `application` from `spring.application.name` and `cloud` from `factory.cloud`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. ObservabilityConfig uses `MeterRegistry` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ObservabilityConfig uses `Value` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ObservabilityConfig uses `MeterRegistryCustomizer` in this file.

## Training

1. What is `ObservabilityConfig` responsible for?
2. Which beans does `ObservabilityConfig` define?
3. What does the `factoryMeters` bean of `ObservabilityConfig` take?

### Answers

1. The factory's meters: the listener that meters runs, their steps, models and people's requests, the one that meters notices to people, a registry filter that drops any application meter with a tag key outside `AppMeters.ALLOWED_TAG_KEYS`, and the `application` and `cloud` tags on every meter.
2. `denyHighCardinalityAppTags`, `factoryMeters`, `meteredNoticeListener`, `commonTags`.
3. `factoryMeters` takes `registry` (`MeterRegistry`) and `states` (`RunStates`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/observability/ObservabilityConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/ObservabilityConfig.java).
