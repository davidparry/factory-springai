# MongoBackendProperties

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoBackendProperties.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoBackendProperties.java).

## The type

`factory.mongodb.*`: how the factory leases its context locks.

Annotations: `@ConfigurationProperties("factory.mongodb")`.

Public surface:

- `Duration getLockLease()`
- `void setLockLease(Duration lockLease)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MongoBackendProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `MongoBackendProperties` responsible for?
2. Which methods does `MongoBackendProperties` expose?
3. Which project types use `MongoBackendProperties`?

### Answers

1. `factory.mongodb.*`: how the factory leases its context locks.
2. `getLockLease`, `setLockLease`.
3. [MongoMemoryAutoConfiguration](MongoMemoryAutoConfiguration.md).
