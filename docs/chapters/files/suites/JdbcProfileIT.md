# JdbcProfileIT

Integration suite in `factory-app`, package `com.davidparry.factory.config`. Source: [factory-app/src/integration/java/com/davidparry/factory/config/JdbcProfileIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/config/JdbcProfileIT.java).

## The suite

The jdbc profile on Boot's own JDBC stack: the pooled DataSource comes from the service connection, Boot's Flyway applies the migrations, and Embabel's snapshot store, its context repository and DICE's proposition repository each get their Postgres adapter.

Annotations: `@SpringBootTest`, `@ActiveProfiles({ "local", "jdbc" })`, `@Testcontainers`, `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `bootsOnBootsPoolAndMigrations`: Boots on boots pool and migrations.
- `aRunsSnapshotAndAContextLandInPostgres`: The screen escalates the run before any model is chosen; its finished snapshot is a row.

Helpers it uses:

- [TestImages](../../testsupport/TestImages.md): Every container image used by the test suites, pinned in one place.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `JdbcProfileIT` prove?
2. Which tests does `JdbcProfileIT` run?
3. How do you run `JdbcProfileIT`?

### Answers

1. The jdbc profile on Boot's own JDBC stack: the pooled DataSource comes from the service connection, Boot's Flyway applies the migrations, and Embabel's snapshot store, its context repository and DICE's proposition repository each get their Postgres adapter.
2. `bootsOnBootsPoolAndMigrations`, `aRunsSnapshotAndAContextLandInPostgres`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
