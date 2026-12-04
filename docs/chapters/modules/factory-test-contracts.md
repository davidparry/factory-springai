# factory-test-contracts

Maven module `com.davidparry:factory-test-contracts`, packaged as a jar. Source: [factory-test-contracts/pom.xml](../../../factory-test-contracts/pom.xml).

## The module

What every adapter of a port must do, as abstract test suites. Each backend's tests extend them; this module's own tests run them against core's in-memory adapters.

Parent: [factory-springai](factory-springai.md).

Project modules it uses: [factory-core](factory-core.md).

Libraries: `org.junit.jupiter:junit-jupiter-api`, `org.assertj:assertj-core`, `org.testcontainers:testcontainers`, `com.tngtech.archunit:archunit-junit5` and `org.springframework.modulith:spring-modulith-core`.

Packages:

- [`com.davidparry.factory.contract`](../contract/BoardEventsContract.md), in Test contracts: 17 types
- [`com.davidparry.factory.testsupport`](../testsupport/TestImages.md), in Test support: 2 types

Test sources: 35 files under `src/test/java` and 0 under `src/integration/java`.

## Training

1. What does the `factory-test-contracts` module hold?
2. Which project modules does `factory-test-contracts` use?
3. Which packages does `factory-test-contracts` hold?

### Answers

1. What every adapter of a port must do, as abstract test suites.
2. `factory-core`.
3. `com.davidparry.factory.contract`, `com.davidparry.factory.testsupport`.
