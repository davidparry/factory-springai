# AzureModule

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/AzureModule.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/AzureModule.java).

## The type

The azure module: Cosmos DB as `cosmos` for every memory part, episodes and context locks.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-azure/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `AzureModule` responsible for?
2. Which methods does `AzureModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The azure module: Cosmos DB as `cosmos` for every memory part, episodes and context locks.
2. `name`, `backends`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/AzureModuleTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/AzureModuleTest.java) is the first test of `AzureModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `itServesEveryMemoryPartAsCosmosOnly`.
