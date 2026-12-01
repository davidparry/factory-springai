package com.davidparry.factory.adapter.jdbc;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A fresh schema refuses a second active proposition on one subject. There is no later migration:
 * the unique index is part of V1.
 */
class MemoryMigrationsIT {

    private static final String SCHEMA = "fresh";

    private final DataSource dataSource = JdbcMemoryDatabase.dataSource();

    private final JdbcClient jdbc = JdbcClient.create(this.dataSource);

    @Test
    void aSecondActivePropositionOnOneSubjectIsRejected() {
        Flyway.configure().dataSource(this.dataSource).schemas(SCHEMA).load().migrate();
        insert("product:billing", "qa:currency", "ACTIVE");

        assertThatThrownBy(() -> insert("product:billing", "qa:currency", "ACTIVE"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    private void insert(String context, String subject, String status) {
        this.jdbc.sql("""
                INSERT INTO fresh.proposition (id, context_id, subject, text, type, confidence, importance, decay,
                level, status, pinned, reinforce_count, sources, producer, created, revised, last_accessed)
                VALUES (gen_random_uuid(), :context, :subject, 'Q: currency? A: EUR', 'PROCEDURAL', 1, 0.8, 0, 0,
                :status, true, 0, '[]', 'human:human', now(), now(), now())
                """)
                .param("context", context)
                .param("subject", subject)
                .param("status", status)
                .update();
    }
}
