# MongoModule

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoModule.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoModule.java).

## The type

The mongodb module: every memory part, episodes and context locks, through Boot's MongoDB client.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`
- `Set<String> autoConfigurations()`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-mongodb/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `MongoModule` responsible for?
2. Which methods does `MongoModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The mongodb module: every memory part, episodes and context locks, through Boot's MongoDB client.
2. `name`, `backends`, `autoConfigurations`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-mongodb/src/test/java/com/davidparry/factory/adapter/mongodb/MongoModuleTest.java](../../../../backends/factory-mongodb/src/test/java/com/davidparry/factory/adapter/mongodb/MongoModuleTest.java) is the first test of `MongoModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `itServesEveryMemoryPartOnly`, `bootsMongoClientAndSpringDataAreLeftOutUntilAComponentUsesMongo`.
