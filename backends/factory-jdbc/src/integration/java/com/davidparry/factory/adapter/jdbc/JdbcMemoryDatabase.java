package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;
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
                TRUNCATE TABLE memory_entry, memory_board, context_entry, context_binding, memory_context,
                proposition, improvement_judgment, improvement_turn, improvement_pass, episode RESTART IDENTITY CASCADE
                """)
                .update();
    }

    static MemoryStore memoryStore(Clock clock) {
        clear();
        return new JdbcMemoryStore(JDBC, TRANSACTIONS, clock);
    }

    static ContextRepository contextRepository() {
        clear();
        return new JdbcContextRepository(JDBC, TRANSACTIONS);
    }

    static PropositionRepository propositionRepository() {
        clear();
        return new JdbcPropositionRepository(JDBC, TRANSACTIONS, JsonMapper.builder().build());
    }

    static ContextLocks contextLocks() {
        return new JdbcContextLocks(JDBC, TRANSACTIONS);
    }

    static ImprovementStore improvementStore() {
        clear();
        return new JdbcImprovementStore(JDBC, TRANSACTIONS);
    }

    static ImprovementStore anotherImprovementStore() {
        return new JdbcImprovementStore(JDBC, TRANSACTIONS);
    }

    static EpisodeRepository episodeRepository() {
        clear();
        return new JdbcEpisodeRepository(JDBC, JsonMapper.builder().build());
    }

    /** For tests that migrate a schema of their own. */
    static DataSource dataSource() {
        return DATA_SOURCE;
    }

    /** For tests that write a row the adapter never would. */
    static JdbcClient jdbc() {
        return JDBC;
    }
}
