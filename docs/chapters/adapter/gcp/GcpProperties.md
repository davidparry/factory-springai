# GcpProperties

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpProperties.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/GcpProperties.java).

## The type

`factory.gcp`: the project the GCP adapters use and, for an emulator, its endpoint. With no endpoint they call Google's own APIs with Application Default Credentials, the way Google's clients do when no `*_EMULATOR_HOST` is set. The project is required once a GCP bean is built; local boot builds none.

Annotations: `@ConfigurationProperties("factory.gcp")`.

Public surface:

- `String getEndpoint()`
- `void setEndpoint(String endpoint)`
- `String getProject()`
- `void setProject(String project)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. GcpProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `GcpProperties` responsible for?
2. Which methods does `GcpProperties` expose?
3. What does the test `anEndpointMeansAnEmulatorAndNoneMeansGoogle` cover?

### Answers

1. `factory.gcp`: the project the GCP adapters use and, for an emulator, its endpoint.
2. `getEndpoint`, `setEndpoint`, `getProject`, `setProject`.
3. `anEndpointMeansAnEmulatorAndNoneMeansGoogle` in [backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpPropertiesTest.java](../../../../backends/factory-gcp/src/test/java/com/davidparry/factory/adapter/gcp/GcpPropertiesTest.java) is the first test of `GcpProperties`. It exercises the behavior named by that method: an endpoint means an emulator and none means google. Other tests in that file: `theProjectIsRequiredOnceABeanNeedsIt`.
