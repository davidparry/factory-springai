# factory-aws

Maven module `com.davidparry:factory-aws`, packaged as a jar. Source: [backends/factory-aws/pom.xml](../../../backends/factory-aws/pom.xml).

## The module

SQS intake, SNS notices, the S3 archive, Secrets Manager, and DynamoDB spend and memory.

Each adapter talks to one AWS API: the region's own endpoint with the SDK's default credential chain, or the Floci emulator and its keys in tests. Nothing is built unless a component's backend is aws or dynamodb.

Parent: [factory-backends](factory-backends.md).

Project modules it uses: [factory-core](factory-core.md) (test-jar, test).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `software.amazon.awssdk:sqs`, `software.amazon.awssdk:sns`, `software.amazon.awssdk:dynamodb`, `software.amazon.awssdk:s3`, `software.amazon.awssdk:secretsmanager`, `software.amazon.awssdk:url-connection-client`, `software.amazon.awssdk:sts` (runtime), `org.testcontainers:testcontainers-junit-jupiter` (test) and `io.floci:testcontainers-floci-aws` (test).

Packages:

- [`com.davidparry.factory.adapter.aws`](../adapter/aws/AwsAutoConfiguration.md), in Adapter: AWS: 17 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-aws/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [AwsModule](../adapter/aws/AwsModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-aws/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [AwsAutoConfiguration](../adapter/aws/AwsAutoConfiguration.md) and [DynamoMemoryAutoConfiguration](../adapter/aws/DynamoMemoryAutoConfiguration.md), each an auto-configuration.

Test sources: 11 files under `src/test/java` and 16 under `src/integration/java`.

## Training

1. What does the `factory-aws` module hold?
2. Which project modules does `factory-aws` use?
3. How does `factory-aws` register its classes?

### Answers

1. SQS intake, SNS notices, the S3 archive, Secrets Manager, and DynamoDB spend and memory.
2. `factory-core` (test-jar, test) and `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `AwsModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `AwsAutoConfiguration`, `DynamoMemoryAutoConfiguration`.
