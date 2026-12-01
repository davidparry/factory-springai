# AdminConfig

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AdminConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AdminConfig.java).

## The type

The admin API's token gate. Outside the local profile the process refuses to start without `factory.admin.token`.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `AdminTokenFilter adminTokenFilter(Environment environment)`
- `RunTokenFilter runTokenFilter(Environment environment)`
- `ApplicationRunner adminTokenRequired(Environment environment)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. AdminConfig uses `ApplicationRunner` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AdminConfig uses `Bean` in this file.

## Training

1. What is `AdminConfig` responsible for?
2. Which beans does `AdminConfig` define?
3. Which tests use `AdminConfig`?

### Answers

1. The admin API's token gate.
2. `adminTokenFilter`, `runTokenFilter`, `adminTokenRequired`.
3. [AdminControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java), [ContextAdminControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java), [HumanRequestControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/HumanRequestControllerTest.java), [PrometheusControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/PrometheusControllerTest.java) and [RunControllerTest](../../../factory-app/src/test/java/com/davidparry/factory/admin/RunControllerTest.java).
