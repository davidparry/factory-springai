package com.davidparry.factory.adapter.jdbc;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A schema 0.0.13 migrated moves to DICE's propositions: the propositions it kept by subject are
 * dropped, and the new table keeps each proposition as one document under its id and context.
 */
class MemoryMigrationsIT {

    private static final String SCHEMA = "fresh";

    private final DataSource dataSource = JdbcMemoryDatabase.dataSource();

    private final JdbcClient jdbc = JdbcClient.create(this.dataSource);

    @Test
    void theOldPropositionsGiveWayToDicePropositions() {
        Flyway.configure().dataSource(this.dataSource).schemas(SCHEMA).target("1").load().migrate();
        this.jdbc.sql("""
                INSERT INTO fresh.proposition (id, context_id, subject, text, type, confidence, importance, decay,
                level, status, pinned, reinforce_count, sources, producer, created, revised, last_accessed)
                VALUES (gen_random_uuid(), 'product:billing', 'qa:currency', 'Q: currency? A: EUR', 'PROCEDURAL', 1,
                0.8, 0, 0, 'ACTIVE', true, 0, '[]', 'human:human', now(), now(), now())
                """)
                .update();

        Flyway.configure().dataSource(this.dataSource).schemas(SCHEMA).load().migrate();

        assertThat(this.jdbc.sql("""
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'fresh' AND table_name = 'proposition'
                """).query(String.class).list()).containsExactlyInAnyOrder("id", "context_id", "document", "embedding");
        assertThat(this.jdbc.sql("SELECT COUNT(*) FROM fresh.proposition").query(Integer.class).single()).isZero();
    }
}
