# SecurityScanConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/SecurityScanConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/SecurityScanConfig.java).

## The type

Standalone security review of a repository named by a local path or a public URL. The tree is confined as `ApplicationSources` confines an application, then scanned through the spec server.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@EnableConfigurationProperties(SpecProperties.class)`.

Beans:

- `SecurityScanner securityScanner(ApplicationSources sources, SpecProperties spec)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. SecurityScanConfig uses `EnableConfigurationProperties` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. SecurityScanConfig uses `Bean` in this file.

## Training

1. What is `SecurityScanConfig` responsible for?
2. Which beans does `SecurityScanConfig` define?
3. What does the test `theBeanScansThroughTheConfinedSources` cover?

### Answers

1. Standalone security review of a repository named by a local path or a public URL.
2. `securityScanner`.
3. `theBeanScansThroughTheConfinedSources` in [factory-core/src/test/java/com/davidparry/factory/config/SecurityScanConfigTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/SecurityScanConfigTest.java) is the first test of `SecurityScanConfig`. It exercises the behavior named by that method: the bean scans through the confined sources.
