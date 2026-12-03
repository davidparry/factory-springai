# JdbcModule

Package `com.davidparry.factory.adapter.jdbc`. Source: [backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcModule.java](../../../../backends/factory-jdbc/src/main/java/com/davidparry/factory/adapter/jdbc/JdbcModule.java).

## The type

The jdbc module: run snapshots, contexts, long-term memory and the improvement replay, on Postgres.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`
- `Set<String> autoConfigurations()`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-jdbc/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `JdbcModule` responsible for?
2. Which methods does `JdbcModule` expose?
3. What does the test `jdbcServesMemoryPartsAndTheImprovementReplay` cover?

### Answers

1. The jdbc module: run snapshots, contexts, long-term memory and the improvement replay, on Postgres.
2. `name`, `backends`, `autoConfigurations`.
3. `jdbcServesMemoryPartsAndTheImprovementReplay` in [backends/factory-jdbc/src/test/java/com/davidparry/factory/adapter/jdbc/JdbcModuleTest.java](../../../../backends/factory-jdbc/src/test/java/com/davidparry/factory/adapter/jdbc/JdbcModuleTest.java) is the first test of `JdbcModule`. It exercises the behavior named by that method: jdbc serves memory parts and the improvement replay. Other tests in that file: `theAutoConfigurationBuildsEachAdapter`.
