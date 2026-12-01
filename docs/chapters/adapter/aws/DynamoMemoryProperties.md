# DynamoMemoryProperties

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryProperties.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoMemoryProperties.java).

## The type

`factory.dynamodb.*`: the memory tables' names and how the factory leases its context locks.

Annotations: `@ConfigurationProperties("factory.dynamodb")`.

Public surface:

- `String getTablePrefix()`
- `void setTablePrefix(String tablePrefix)`
- `Duration getLockLease()`
- `void setLockLease(Duration lockLease)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. DynamoMemoryProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `DynamoMemoryProperties` responsible for?
2. Which methods does `DynamoMemoryProperties` expose?
3. What does the test `everyMemoryPartOnDynamodbGetsItsAdapter` cover?

### Answers

1. `factory.dynamodb.*`: the memory tables' names and how the factory leases its context locks.
2. `getTablePrefix`, `setTablePrefix`, `getLockLease`, `setLockLease`.
3. `everyMemoryPartOnDynamodbGetsItsAdapter` in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoMemoryAutoConfigurationIT.java): Puts every memory part on `dynamodb` and checks that each gets its DynamoDB adapter, that `DynamoMemoryProperties` binds the table prefix and lock lease, and that the board takes an append.
