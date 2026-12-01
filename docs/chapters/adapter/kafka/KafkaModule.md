# KafkaModule

Package `com.davidparry.factory.adapter.kafka`. Source: [backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaModule.java](../../../../backends/factory-kafka/src/main/java/com/davidparry/factory/adapter/kafka/KafkaModule.java).

## The type

The kafka module: run intake and notices, and board events, through Boot's Kafka clients.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`
- `Set<String> autoConfigurations()`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-kafka/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `KafkaModule` responsible for?
2. Which methods does `KafkaModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The kafka module: run intake and notices, and board events, through Boot's Kafka clients.
2. `name`, `backends`, `autoConfigurations`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaModuleTest.java](../../../../backends/factory-kafka/src/test/java/com/davidparry/factory/adapter/kafka/KafkaModuleTest.java) is the first test of `KafkaModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `itServesMessagesAndBoardEventsOnly`, `bootsKafkaClientsAreLeftOutUntilAComponentUsesKafka`.
