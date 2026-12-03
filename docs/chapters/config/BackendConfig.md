# BackendConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/BackendConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/BackendConfig.java).

## The type

Backend selection: the startup check that every selected backend is packaged, and what `/actuator/info` reports about modules and backends.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `static BackendCheck backendCheck()`: Checks every selected backend against the packaged modules before any other bean is built.
- `BackendInfoContributor backendInfoContributor(Environment environment, ResourceLoader resources)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. BackendConfig uses `Bean` in this file.

## Training

1. What is `BackendConfig` responsible for?
2. Which beans does `BackendConfig` define?
3. What does the `backendInfoContributor` bean of `BackendConfig` take?

### Answers

1. Backend selection: the startup check that every selected backend is packaged, and what `/actuator/info` reports about modules and backends.
2. `backendCheck`, `backendInfoContributor`.
3. `backendInfoContributor` takes `environment` (`Environment`) and `resources` (`ResourceLoader`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/BackendConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/BackendConfig.java).
