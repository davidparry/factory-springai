# SpecProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/SpecProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/SpecProperties.java).

## The type

`factory.spec`: the factory-spec-mcp jar each checkout's spec server runs, the one bundled in the application unless `jar` names another, and how long a server may go without a call before it is closed, ten minutes unless `idle` names a positive duration.

Annotations: `@ConfigurationProperties("factory.spec")`.

Public surface:

- `SpecProperties(String jar, Duration idle)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. SpecProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `SpecProperties` responsible for?
2. How is a `SpecProperties` constructed?
3. Which project types use `SpecProperties`?

### Answers

1. `factory.spec`: the factory-spec-mcp jar each checkout's spec server runs, the one bundled in the application unless `jar` names another, and how long a server may go without a call before it is closed, ten minutes unless `idle` names a positive duration.
2. `SpecProperties(String jar, Duration idle)`
3. [SecurityScanConfig](SecurityScanConfig.md) and [SpecConfig](SpecConfig.md).
