# factory-backends

Maven module `com.davidparry:factory-backends`, packaged as a pom. Source: [backends/pom.xml](../../../backends/pom.xml).

## The module

One module per technology. Each implements core's ports and proves it by extending the suites in factory-test-contracts, except a model provider's, which implements ProviderSupport.

Parent: [factory-springai](factory-springai.md).

Modules it builds: [factory-jdbc](factory-jdbc.md), [factory-aws](factory-aws.md), [factory-gcp](factory-gcp.md), [factory-kafka](factory-kafka.md), [factory-redis](factory-redis.md), [factory-mongodb](factory-mongodb.md), [factory-azure](factory-azure.md), [factory-obsidian](factory-obsidian.md) and [factory-modeljars](factory-modeljars.md).

Project modules it uses: [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test). Every module it builds inherits these dependencies.

Plugins:

- `jacoco-maven-plugin`

## Training

1. What does the `factory-backends` module hold?
2. Which modules does `factory-backends` build?
3. Which plugins does `factory-backends` configure?

### Answers

1. One module per technology.
2. `factory-jdbc`, `factory-aws`, `factory-gcp`, `factory-kafka`, `factory-redis`, `factory-mongodb`, `factory-azure`, `factory-obsidian`, `factory-modeljars`.
3. `jacoco-maven-plugin`.
