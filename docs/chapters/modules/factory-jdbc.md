# factory-jdbc

Maven module `com.davidparry:factory-jdbc`, packaged as a jar. Source: [backends/factory-jdbc/pom.xml](../../../backends/factory-jdbc/pom.xml).

## The module

Postgres memory: board, contexts, long-term propositions and locks, with Flyway migrations.

Parent: [factory-backends](factory-backends.md).

It inherits [factory-core](factory-core.md) and [factory-test-contracts](factory-test-contracts.md) (test) from [factory-backends](factory-backends.md).

Libraries: `org.springframework.boot:spring-boot-starter-jdbc`, `org.springframework.boot:spring-boot-flyway`, `org.flywaydb:flyway-database-postgresql` (runtime), `org.postgresql:postgresql` (runtime), `org.testcontainers:testcontainers-junit-jupiter` (test) and `org.testcontainers:testcontainers-postgresql` (test).

Packages:

- [`com.davidparry.factory.adapter.jdbc`](../adapter/jdbc/JdbcContextLocks.md), in Adapter: JDBC: 8 types

Registers:

- [`META-INF/services/com.davidparry.factory.backend.FactoryModule`](../../../backends/factory-jdbc/src/main/resources/META-INF/services/com.davidparry.factory.backend.FactoryModule): [JdbcModule](../adapter/jdbc/JdbcModule.md), a `FactoryModule` service.
- [`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`](../../../backends/factory-jdbc/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): [JdbcMemoryAutoConfiguration](../adapter/jdbc/JdbcMemoryAutoConfiguration.md), an auto-configuration.

Files:

- [`src/main/resources/db/migration/V1__memory.sql`](../files/migrations/V1__memory-sql.md): The tables the jdbc backend keeps memory in, which Flyway creates on the first startup a component uses jdbc: memory\_board and memory\_entry for the board JdbcMemoryStore keeps, memory\_context, context\_entry and context\_binding for the contexts of JdbcContextRepository, and proposition for the long-term memory of JdbcPropositionRepository, and improvement\_pass, improvement\_turn and improvement\_judgment for the replay a finished pass leaves for the improvement workflow.
- [`src/main/resources/db/migration/V2__memory_provenance.sql`](../files/migrations/V2__memory_provenance-sql.md): Where memory comes from: the authority a proposition was stated with and the time it held, and the board entry a context entry was promoted from.
- [`src/main/resources/db/migration/V3__episodes.sql`](../files/migrations/V3__episodes-sql.md): Episodes: what each step of a finished run did and how it ended, one row each.

Test sources: 3 files under `src/test/java` and 11 under `src/integration/java`.

## Training

1. What does the `factory-jdbc` module hold?
2. Which project modules does `factory-jdbc` use?
3. How does `factory-jdbc` register its classes?

### Answers

1. Postgres memory: board, contexts, long-term propositions and locks, with Flyway migrations.
2. `factory-core` and `factory-test-contracts` (test), inherited from `factory-backends`.
3. `META-INF/services/com.davidparry.factory.backend.FactoryModule` names `JdbcModule`; `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` names `JdbcMemoryAutoConfiguration`.
