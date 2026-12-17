# application-e2e-mix.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/integration/resources/application-e2e-mix.yml](../../../../factory-app/src/integration/resources/application-e2e-mix.yml).

## The file

The mix E2E stack, beside the local profile: the README's mix of backends, with the board, contexts, long-term memory and episodes on MongoDB, the context locks on Redis and run messages on Kafka. Spend, the archive and secrets stay local. The test points each client at its container.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.messages`

## Training

1. What is `application-e2e-mix.yml` for?
2. Which settings does `application-e2e-mix.yml` set?
3. Which tests run with the `e2e-mix` profile?

### Answers

1. The mix E2E stack, beside the local profile: the README's mix of backends, with the board, contexts, long-term memory and episodes on MongoDB, the context locks on Redis and run messages on Kafka.
2. `factory.memory`, `factory.messages`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
