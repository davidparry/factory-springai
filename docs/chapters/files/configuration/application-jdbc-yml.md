# application-jdbc.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-jdbc.yml](../../../../factory-app/src/main/resources/application-jdbc.yml).

## The file

Memory in Postgres: process snapshots, memory contexts and propositions survive a restart. Add it to a cloud profile, for example --spring.profiles.active=local,jdbc. Boot builds the pool, Flyway (db/migration), JdbcClient and transactions from spring.datasource.\* and spring.flyway.\*, and SPRING\_DATASOURCE\_URL, SPRING\_DATASOURCE\_USERNAME and SPRING\_DATASOURCE\_PASSWORD override the values below.

Settings:

- `spring`
- `spring.datasource`
- `factory`: bound to [CloudProperties](../../config/CloudProperties.md).
- `factory.memory`: bound to [MemoryProperties](../../config/MemoryProperties.md).
- `factory.improvement`: bound to [ImprovementProperties](../../config/ImprovementProperties.md).

## Training

1. What is `application-jdbc.yml` for?
2. Which settings does `application-jdbc.yml` set?
3. Which tests run with the `jdbc` profile?

### Answers

1. Memory in Postgres: process snapshots, memory contexts and propositions survive a restart.
2. `spring.datasource`, `factory.memory`, `factory.improvement`.
3. [BackendBootIT](../suites/BackendBootIT.md), [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [E2EStack](../../../../factory-app/src/integration/java/com/davidparry/factory/e2e/E2EStack.java) and [JdbcProfileIT](../suites/JdbcProfileIT.md) name it.
