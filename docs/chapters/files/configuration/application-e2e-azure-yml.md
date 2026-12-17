# application-e2e-azure.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/integration/resources/application-e2e-azure.yml](../../../../factory-app/src/integration/resources/application-e2e-azure.yml).

## The file

The azure E2E stack, beside the aws profile: every memory part and episodes on Cosmos DB, while messages, the archive, secrets and spend stay on AWS. The Cosmos DB account comes from the environment in production, so the test brings Floci Azure's as a bean.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).

## Training

1. What is `application-e2e-azure.yml` for?
2. Which settings does `application-e2e-azure.yml` set?
3. Which tests run with the `e2e-azure` profile?

### Answers

1. The azure E2E stack, beside the aws profile: every memory part and episodes on Cosmos DB, while messages, the archive, secrets and spend stay on AWS.
2. `factory.memory`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
