# CosmosMemoryProperties

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryProperties.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosMemoryProperties.java).

## The type

`factory.cosmos.*`: the database the memory containers live in and how the factory leases its context locks. The account's endpoint and key are not here: see `CosmosAccount`.

Annotations: `@ConfigurationProperties("factory.cosmos")`.

Public surface:

- `String getDatabase()`
- `void setDatabase(String database)`
- `Duration getLockLease()`
- `void setLockLease(Duration lockLease)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CosmosMemoryProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `CosmosMemoryProperties` responsible for?
2. Which methods does `CosmosMemoryProperties` expose?
3. Which project types use `CosmosMemoryProperties`?

### Answers

1. `factory.cosmos.*`: the database the memory containers live in and how the factory leases its context locks.
2. `getDatabase`, `setDatabase`, `getLockLease`, `setLockLease`.
3. [CosmosMemoryAutoConfiguration](CosmosMemoryAutoConfiguration.md).
