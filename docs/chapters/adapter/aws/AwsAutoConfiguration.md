# AwsAutoConfiguration

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsAutoConfiguration.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/AwsAutoConfiguration.java).

## The type

SQS and SNS for messages, S3 for the archive and Secrets Manager for secrets when their backend is `aws`, and DynamoDB for spend when its backend is `dynamodb`. Core wraps each in the run intake, notice, archive or secret source the domain uses, or in the token ledger every instance shares. Each bean talks to one API.

Annotations: `@AutoConfiguration`, `@ConditionalOnBackend({ "aws", "dynamodb" })`, `@EnableConfigurationProperties(AwsProperties.class)`.

Beans:

- `SqsMessageQueue awsIntakeQueue(AwsProperties aws, CloudProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "aws")`
- `SnsMessageTopic awsStatusTopic(AwsProperties aws, CloudProperties properties)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "aws")`
- `S3ObjectStore awsObjects(AwsProperties aws)` when `@ConditionalOnBackend(component = BackendComponent.ARCHIVE, value = "aws")`
- `AwsSecretReader awsSecrets(AwsProperties aws)` when `@ConditionalOnBackend(component = BackendComponent.SECRETS, value = "aws")`
- `DynamoSpendStore dynamoSpend(AwsProperties aws)` when `@ConditionalOnBackend(component = BackendComponent.SPEND, value = "dynamodb")`

Registered as an auto-configuration in [META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports](../../../../backends/factory-aws/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. AwsAutoConfiguration uses `AutoConfiguration` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. AwsAutoConfiguration uses `Bean` in this file.

## Training

1. What is `AwsAutoConfiguration` responsible for?
2. Which beans does `AwsAutoConfiguration` define?
3. What does the test `withoutAnEndpointOrKeysTheClientsAreBuiltForTheRegion` cover?

### Answers

1. SQS and SNS for messages, S3 for the archive and Secrets Manager for secrets when their backend is `aws`, and DynamoDB for spend when its backend is `dynamodb`.
2. `awsIntakeQueue`, `awsStatusTopic`, `awsObjects`, `awsSecrets`, `dynamoSpend`.
3. `withoutAnEndpointOrKeysTheClientsAreBuiltForTheRegion` in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/AwsAutoConfigurationIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/AwsAutoConfigurationIT.java): The secret reader calls AWS only on a read, so the context starts without reaching a region. Without keys the SDK reads the AWS profile, so the machine's own is swapped for an empty one. Other tests in that file: `awsAndDynamodbPutEachComponentOnItsAwsPort`, `eachComponentChoosesAwsOnItsOwn`, `otherBackendsLeaveTheModuleOut`, `oneKeyWithoutTheOtherFailsStartup`.
