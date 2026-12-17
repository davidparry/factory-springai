# application-e2e-redis.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/integration/resources/application-e2e-redis.yml](../../../../factory-app/src/integration/resources/application-e2e-redis.yml).

## The file

The redis E2E stack, beside the aws profile: every memory part, episodes and spend on Redis, run messages and board events on Kafka, and the archive and secrets on AWS.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.spend`
- `factory.messages`

## Training

1. What is `application-e2e-redis.yml` for?
2. Which settings does `application-e2e-redis.yml` set?
3. Which tests run with the `e2e-redis` profile?

### Answers

1. The redis E2E stack, beside the aws profile: every memory part, episodes and spend on Redis, run messages and board events on Kafka, and the archive and secrets on AWS.
2. `factory.memory`, `factory.spend`, `factory.messages`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
