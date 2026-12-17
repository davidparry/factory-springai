# application-e2e-aws.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/integration/resources/application-e2e-aws.yml](../../../../factory-app/src/integration/resources/application-e2e-aws.yml).

## The file

The aws E2E stack, beside the aws profile: every memory part and episodes on DynamoDB, so the whole application runs on AWS services. Only the backend choice lives here; endpoints and keys come from Floci.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).

## Training

1. What is `application-e2e-aws.yml` for?
2. Which settings does `application-e2e-aws.yml` set?
3. Which tests run with the `e2e-aws` profile?

### Answers

1. The aws E2E stack, beside the aws profile: every memory part and episodes on DynamoDB, so the whole application runs on AWS services.
2. `factory.memory`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
