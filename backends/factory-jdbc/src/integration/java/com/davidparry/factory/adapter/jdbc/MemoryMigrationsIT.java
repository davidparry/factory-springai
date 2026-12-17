package com.davidparry.factory.adapter.jdbc;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A fresh schema refuses a second active proposition on one subject: the unique index is part of
 * V1, and no later migration changes it. A schema created by V1 takes V2 with its rows intact.
 */
class MemoryMigrationsIT {

    private final DataSource dataSource = JdbcMemoryDatabase.dataSource();

    private final JdbcClient jdbc = JdbcClient.create(this.dataSource);

    @Test
    void aSecondActivePropositionOnOneSubjectIsRejected() {
        Flyway.configure().dataSource(this.dataSource).schemas("fresh").load().migrate();
        insert("fresh", "qa:currency");

        assertThatThrownBy(() -> insert("fresh", "qa:currency")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void aRowWrittenUnderV1IsKeptByV2WithoutProvenance() {
        Flyway.configure().dataSource(this.dataSource).schemas("upgrade").target("1").load().migrate();
        insert("upgrade", "qa:currency");

        Flyway.configure().dataSource(this.dataSource).schemas("upgrade").load().migrate();

        assertThat(this.jdbc.sql("SELECT subject, authority, valid_from, valid_to FROM upgrade.proposition")
                .query().listOfRows()).singleElement().satisfies(row -> assertThat(row)
                        .containsEntry("subject", "qa:currency").containsEntry("authority", null)
                        .containsEntry("valid_from", null).containsEntry("valid_to", null));
        assertThat(this.jdbc.sql("""
                SELECT table_name, column_name, is_nullable FROM information_schema.columns
                WHERE table_schema = 'upgrade' AND column_name LIKE 'origin_%'
                """).query().listOfRows())
                .extracting(row -> row.get("table_name") + "." + row.get("column_name") + " " + row.get("is_nullable"))
                .containsExactlyInAnyOrder("context_entry.origin_work YES", "context_entry.origin_sequence YES",
                        "context_binding.origin_work YES", "context_binding.origin_sequence YES");
    }

    private void insert(String schema, String subject) {
        this.jdbc.sql("""
                INSERT INTO %s.proposition (id, context_id, subject, text, type, confidence, importance, decay,
                level, status, pinned, reinforce_count, sources, producer, created, revised, last_accessed)
                VALUES (gen_random_uuid(), 'product:billing', :subject, 'Q: currency? A: EUR', 'PROCEDURAL', 1, 0.8,
                0, 0, 'ACTIVE', true, 0, '[]', 'human:human', now(), now(), now())
                """.formatted(schema))
                .param("subject", subject)
                .update();
    }
}
