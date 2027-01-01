# AdminConfig

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AdminConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AdminConfig.java).

## The type

The admin API's token gate. The process refuses to start without `factory.admin.token` or a person under `factory.admin.people` outside the local profile, and on it too once an inbox sends notices outside this process. Outside the local profile it also refuses to start without `factory.runs.token`.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `AdminTokenFilter adminTokenFilter(Environment environment)`
- `RunTokenFilter runTokenFilter(Environment environment)`
- `MetricsTokenFilter metricsTokenFilter(Environment environment)`
- `ApplicationRunner adminTokenRequired(Environment environment)`
- `ApplicationRunner runTokenRequired(Environment environment)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. AdminConfig uses `ApplicationRunner` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AdminConfig uses `Bean` in this file.

## Training

1. What is `AdminConfig` responsible for?
2. Which beans does `AdminConfig` define?
3. What does the test `outsideTheLocalProfileTheAdminTokenOrAPersonsTokenIsRequired` cover?

### Answers

1. The admin API's token gate.
2. `adminTokenFilter`, `runTokenFilter`, `metricsTokenFilter`, `adminTokenRequired`, `runTokenRequired`.
3. `outsideTheLocalProfileTheAdminTokenOrAPersonsTokenIsRequired` in [factory-app/src/test/java/com/davidparry/factory/admin/AdminConfigTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminConfigTest.java) is the first test of `AdminConfig`. It exercises the behavior named by that method: outside the local profile the admin token or a persons token is required. Other tests in that file: `onTheLocalProfileAnInboxThatSendsOutsideTheProcessNeedsAToken`, `outsideTheLocalProfileTheRunTokenIsRequired`, `theFiltersAreBuiltFromTheEnvironment`.
