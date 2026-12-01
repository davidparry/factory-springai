# BackendAutoConfigurationFilter

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendAutoConfigurationFilter.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendAutoConfigurationFilter.java).

## The type

Leaves out the Spring Boot auto-configuration a module's technology brings, such as the DataSource and Flyway for jdbc, unless some component uses one of that module's backends. A packaged module nobody selected then opens no connection and reports no health, so no profile has to list exclusions.

Public surface:

- `void setEnvironment(Environment environment)`
- `void setBeanClassLoader(ClassLoader classLoader)`
- `boolean[] match(String[] autoConfigurationClasses, AutoConfigurationMetadata metadata)`

Registered as an `AutoConfigurationImportFilter` in [META-INF/spring.factories](../../../factory-core/src/main/resources/META-INF/spring.factories).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. BackendAutoConfigurationFilter uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. BackendAutoConfigurationFilter implements `BeanClassLoaderAware`.
- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. BackendAutoConfigurationFilter implements `AutoConfigurationImportFilter`.

## Training

1. What is `BackendAutoConfigurationFilter` responsible for?
2. Which methods does `BackendAutoConfigurationFilter` expose?
3. What does the test `aPackagedModuleNoComponentUsesBringsNoAutoConfiguration` cover?

### Answers

1. Leaves out the Spring Boot auto-configuration a module's technology brings, such as the DataSource and Flyway for jdbc, unless some component uses one of that module's backends.
2. `setEnvironment`, `setBeanClassLoader`, `match`.
3. `aPackagedModuleNoComponentUsesBringsNoAutoConfiguration` in [factory-core/src/test/java/com/davidparry/factory/backend/BackendAutoConfigurationFilterTest.java](../../../factory-core/src/test/java/com/davidparry/factory/backend/BackendAutoConfigurationFilterTest.java) is the first test of `BackendAutoConfigurationFilter`. It exercises the behavior named by that method: a packaged module no component uses brings no auto configuration. Other tests in that file: `oneComponentUsingTheModuleBringsAllOfIt`.
