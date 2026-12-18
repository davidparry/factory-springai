# SpecConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/SpecConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/SpecConfig.java).

## The type

The spec server. Each checkout gets its own factory-spec-mcp process rooted at it, started from the jar `factory.spec.jar` names, the one bundled in the application by default, when a step first asks for its tools. A server that goes `factory.spec.idle` without a call is closed and started again on the next one, and every server is closed with the application. A checkout whose server does not start blocks the catalog step, the first step that writes requirements, with the reason. Each server runs its checkout's tests for the testing steps as `factory.tests.run` allows.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties({ SpecProperties.class, TestRunProperties.class })`.

Beans:

- `SpecSessions specSessions(SpecProperties properties, TestRunProperties runs)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. SpecConfig uses `EnableConfigurationProperties` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. SpecConfig uses `Bean` in this file.

## Training

1. What is `SpecConfig` responsible for?
2. Which beans does `SpecConfig` define?
3. What does the test `theBeanStartsEachCheckoutsServerFromTheJarTheSettingNames` cover?

### Answers

1. The spec server.
2. `specSessions`.
3. `theBeanStartsEachCheckoutsServerFromTheJarTheSettingNames` in [factory-core/src/test/java/com/davidparry/factory/config/SpecConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/SpecConfigTest.java) is the first test of `SpecConfig`. It exercises the behavior named by that method: the bean starts each checkouts server from the jar the setting names. Other tests in that file: `noJarIsTheBundledOneAndAnIdlePeriodThatIsNotPositiveIsTenMinutes`, `testRunsAreOnForFourMinutesUnlessTheSettingsSayOtherwise`.
