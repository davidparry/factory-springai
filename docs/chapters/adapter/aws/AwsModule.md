# AwsModule

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsModule.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsModule.java).

## The type

The aws module: messages on SQS and SNS, the archive on S3 and secrets on Secrets Manager as `aws`, and spend, run snapshots, contexts and long-term memory on DynamoDB as `dynamodb`.

Public surface:

- `String name()`
- `Set<String> backends(BackendComponent component)`

Registered as a `FactoryModule` service in [META-INF/services/com.davidparry.factory.backend.FactoryModule](../../../../backends/factory-aws/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule).

## Training

1. What is `AwsModule` responsible for?
2. Which methods does `AwsModule` expose?
3. What does the test `theModuleIsFoundOnTheClasspath` cover?

### Answers

1. The aws module: messages on SQS and SNS, the archive on S3 and secrets on Secrets Manager as `aws`, and spend, run snapshots, contexts and long-term memory on DynamoDB as `dynamodb`.
2. `name`, `backends`.
3. `theModuleIsFoundOnTheClasspath` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/AwsModuleTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/AwsModuleTest.java) is the first test of `AwsModule`. It exercises the behavior named by that method: the module is found on the classpath. Other tests in that file: `dynamodbServesEveryMemoryPartAndSpend`.
