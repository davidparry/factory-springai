# ModelJarsScreenAutoConfiguration

Package `com.davidparry.factory.adapter.modeljars`. Source: [backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenAutoConfiguration.java](../../../../backends/factory-modeljars/src/main/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenAutoConfiguration.java).

## The type

The screen's decision service when `factory.screen.backend` is `modeljars`: the model `factory.screen.model` names, run as a decision runtime, and registered with Embabel under , the name `embabel.models.decision.roles.screen` gives the `screen` role. Startup fails unless `factory.screen.num-ctx` is 8192 or more, the model names a marker on the classpath by its full coordinate and the JVM has the flags inference needs. Nothing loads until the first screen.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend(component = BackendComponent.SCREEN, value = ModelJarsDecisions.NAME)`, `@EnableConfigurationProperties(ModelJarsScreenProperties.class)`.

Beans:

- `ModelJarsDecisions modelJarsDecisions(ModelJarsScreenProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.SCREEN, value = ModelJarsDecisions.NAME)`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-modeljars/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelJarsScreenAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ModelJarsScreenAutoConfiguration uses `Bean` in this file.

## Training

1. What is `ModelJarsScreenAutoConfiguration` responsible for?
2. Which beans does `ModelJarsScreenAutoConfiguration` define?
3. What does the test `anotherScreenBackendBuildsNothing` cover?

### Answers

1. The screen's decision service when `factory.screen.backend` is `modeljars`: the model `factory.screen.model` names, run as a decision runtime, and registered with Embabel under , the name `embabel.models.decision.roles.screen` gives the `screen` role.
2. `modelJarsDecisions`.
3. `anotherScreenBackendBuildsNothing` in [backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenAutoConfigurationTest.java](../../../../backends/factory-modeljars/src/test/java/com/davidparry/factory/adapter/modeljars/ModelJarsScreenAutoConfigurationTest.java) is the first test of `ModelJarsScreenAutoConfiguration`. It exercises the behavior named by that method: another screen backend builds nothing. Other tests in that file: `aServableModelIsBuiltUnderItsNameOnlyInAJvmWithTheFlagsInferenceNeeds`, `aModelWithoutAMarkerStopsStartup`, `aWindowTooSmallStopsStartup`, `theDefaultModelHasAMarkerOnTheClasspath`, `aModelInAJvmWithoutTheFlagsIsRefusedNamingThem`.
