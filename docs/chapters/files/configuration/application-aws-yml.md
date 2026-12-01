# application-aws.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-aws.yml](../../../../factory-app/src/main/resources/application-aws.yml).

## The file

AWS adapters: SQS intake, SNS status, DynamoDB spend, S3 archive, Secrets Manager. They use the region's own endpoints and the SDK's default credential chain; E2E points factory.aws.endpoint and the keys at Floci.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.cloud` = `aws`
- `factory.spend`

## Training

1. What is `application-aws.yml` for?
2. Which settings does `application-aws.yml` set?
3. Which tests run with the `aws` profile?

### Answers

1. AWS adapters: SQS intake, SNS status, DynamoDB spend, S3 archive, Secrets Manager.
2. `factory.cloud`, `factory.spend`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
