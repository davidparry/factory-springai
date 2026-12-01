# ModelJarsAutoConfiguration

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsAutoConfiguration.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsAutoConfiguration.java).

## The type

The modeljars provider's support, built whenever the module is packaged, as core's providers' are: settings and packs choose a provider for each agent, so no backend names this one. Nothing loads until a call names a model.

Annotations: `@AutoConfiguration`, `@EnableConfigurationProperties(ModelJarsProperties.class)`.

Beans:

- `ModelJarsSupport modelJarsSupport(ModelJarsProperties properties, ObjectProvider<ObservationRegistry> observations)`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-modeljars/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. ModelJarsAutoConfiguration uses `ObservationRegistry` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ModelJarsAutoConfiguration uses `ObjectProvider` in this file.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelJarsAutoConfiguration uses `AutoConfiguration` in this file.

## Training

1. What is `ModelJarsAutoConfiguration` responsible for?
2. Which beans does `ModelJarsAutoConfiguration` define?
3. What does the test `theSupportIsBuiltWithNoBackendChosenAndReadsTheMarkersOnTheClasspath` cover?

### Answers

1. The modeljars provider's support, built whenever the module is packaged, as core's providers' are: settings and packs choose a provider for each agent, so no backend names this one.
2. `modelJarsSupport`.
3. `theSupportIsBuiltWithNoBackendChosenAndReadsTheMarkersOnTheClasspath` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsAutoConfigurationTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsAutoConfigurationTest.java) is the first test of `ModelJarsAutoConfiguration`. It exercises the behavior named by that method: the support is built with no backend chosen and reads the markers on the classpath. Other tests in that file: `closingTheContextShutsTheModelsDown`, `callsPerModelBelowOneIsRefused`, `callsPerModelIsBound`.
