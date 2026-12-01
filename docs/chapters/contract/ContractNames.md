# ContractNames

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContractNames.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/ContractNames.java).

## The type

Fresh names for queues, topics, buckets, keys and secrets, so tests sharing one emulator never read each other's data. A test names each thing it writes with `unique`, such as `unique("queue")`, rather than a fixed name. Lower-case letters, digits and dashes suit every backend's naming rules.

Public surface:

- `static String unique(String prefix)`: The prefix, a dash and eight hex digits of a random UUID, such as `queue-3f2a9c1d`.

## Training

1. What is `ContractNames` responsible for?
2. Which methods does `ContractNames` expose?
3. Which tests use `ContractNames`?

### Answers

1. Fresh names for queues, topics, buckets, keys and secrets, so tests sharing one emulator never read each other's data.
2. `unique`.
3. [CosmosMemoryAutoConfigurationIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosMemoryAutoConfigurationIT.java), [DynamoMemoryAutoConfigurationIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java), [FlociAws](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/FlociAws.java), [FlociAzure](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/FlociAzure.java), [KafkaBoardEvents](../../../factory-app/src/integration/java/com/davidparry/factory/e2e/KafkaBoardEvents.java), [KafkaBoardEventsIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java), [ModuleArchitectureTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/ModuleArchitectureTest.java), [NoticeInbox](../../../factory-app/src/integration/java/com/davidparry/factory/e2e/NoticeInbox.java) and 2 more.
