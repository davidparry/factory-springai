# application-e2e-obsidian.yml

Spring Boot test configuration in `factory-app`. Source: [factory-app/src/integration/resources/application-e2e-obsidian.yml](../../../../factory-app/src/integration/resources/application-e2e-obsidian.yml).

## The file

The obsidian E2E stack, beside the aws, redis and obsidian profiles. Those keep the board, contexts and locks on Redis and long-term memory and episodes in the vault, so this selects only what they leave open: board events on Kafka, spend on Redis and run messages on Kafka. The archive and secrets stay on AWS. The test points Redis at its container and the vault at a fresh folder.

Settings:

- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.spend`
- `factory.messages`

## Training

1. What is `application-e2e-obsidian.yml` for?
2. Which settings does `application-e2e-obsidian.yml` set?
3. Which tests run with the `e2e-obsidian` profile?

### Answers

1. The obsidian E2E stack, beside the aws, redis and obsidian profiles.
2. `factory.memory`, `factory.spend`, `factory.messages`.
3. [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) name it.
