# application-e2e-mongodb.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/integration/resources/application-e2e-mongodb.yml](../../../../factory-app/src/integration/resources/application-e2e-mongodb.yml).

## The file

The mongodb E2E stack, beside the aws profile: memory, episodes and context locks on MongoDB, run messages and board events on Kafka. Spend, the archive and secrets stay on AWS. Redis locks run on the redis stack, and BackendBootIT boots the README's mix of the two.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.messages`

## Training

1. What is `application-e2e-mongodb.yml` for?
2. Which settings does `application-e2e-mongodb.yml` set?
3. Which tests run with the `e2e-mongodb` profile?

### Answers

1. The mongodb E2E stack, beside the aws profile: memory, episodes and context locks on MongoDB, run messages and board events on Kafka.
2. `factory.memory`, `factory.messages`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
