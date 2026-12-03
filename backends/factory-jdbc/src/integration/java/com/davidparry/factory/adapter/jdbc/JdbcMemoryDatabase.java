package com.davidparry.factory.adapter.jdbc;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.jdbc.JdbcAgentProcessSnapshotStore;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.testsupport.TestImages;

/**
 * One Postgres for the JDBC adapter contract tests. Tables are truncated between tests so each
 * contract starts from an empty store.
 */
final class JdbcMemoryDatabase {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(TestImages.POSTGRES)
            .withDatabaseName("factory")
            .withUsername("factory")
            .withPassword("factory");

    private static final DataSource DATA_SOURCE;

    private static final JdbcClient JDBC;

    private static final TransactionTemplate TRANSACTIONS;

    static {
        POSTGRES.start();
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(POSTGRES.getJdbcUrl());
        hikari.setUsername(POSTGRES.getUsername());
        hikari.setPassword(POSTGRES.getPassword());
        hikari.setMaximumPoolSize(16);
        DATA_SOURCE = new HikariDataSource(hikari);
        Flyway.configure().dataSource(DATA_SOURCE).load().migrate();
        JDBC = JdbcClient.create(DATA_SOURCE);
        TRANSACTIONS = new TransactionTemplate(new DataSourceTransactionManager(DATA_SOURCE));
    }

    private JdbcMemoryDatabase() {
    }

    static void clear() {
        JDBC.sql("""
                TRUNCATE TABLE agent_process_snapshots, memory_context, proposition, improvement_judgment,
                improvement_turn, improvement_pass RESTART IDENTITY CASCADE
                """)
                .update();
    }

    /** Embabel's jdbc snapshot store and the factory's index of it, as the module wires them. */
    static CheckedSnapshots snapshots() {
        clear();
        return new CheckedSnapshots(new JdbcAgentProcessSnapshotStore(new JdbcTemplate(DATA_SOURCE)),
                new JdbcSnapshotIndex(JDBC));
    }

    static ContextRepository contexts() {
        clear();
        return new CheckedContexts(new JdbcContexts(JDBC, new ContextCodec(JsonMapper.builder().build())));
    }

    static PropositionRepository propositions(EmbeddingService embeddings) {
        clear();
        return anotherPropositions(embeddings);
    }

    /** Another process's repository on the same tables, which are not cleared. */
    static PropositionRepository anotherPropositions(EmbeddingService embeddings) {
        return new JdbcPropositions(JDBC, embeddings);
    }

    static ImprovementStore improvementStore() {
        clear();
        return new JdbcImprovementStore(JDBC, TRANSACTIONS);
    }

    static ImprovementStore anotherImprovementStore() {
        return new JdbcImprovementStore(JDBC, TRANSACTIONS);
    }

    /** For tests that migrate a schema of their own. */
    static DataSource dataSource() {
        return DATA_SOURCE;
    }
}
