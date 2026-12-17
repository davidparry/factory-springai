package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * The Postgres adapters for each memory part whose backend is {@code jdbc}, on the
 * {@link JdbcClient} and {@link TransactionTemplate} Boot builds from {@code spring.datasource.*}.
 * Boot runs the Flyway migrations before any {@code JdbcClient} is handed out, so these
 * repositories never see a missing table.
 */
@AutoConfiguration
@ConditionalOnBackend("jdbc")
public class JdbcMemoryAutoConfiguration {

    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "jdbc")
    MemoryStore jdbcMemoryStore(JdbcClient jdbc, TransactionTemplate transactions, Clock clock) {
        return new JdbcMemoryStore(jdbc, transactions, clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "jdbc")
    ContextRepository jdbcContextRepository(JdbcClient jdbc, TransactionTemplate transactions) {
        return new JdbcContextRepository(jdbc, transactions);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "jdbc")
    PropositionRepository jdbcPropositionRepository(JdbcClient jdbc, TransactionTemplate transactions,
            JsonMapper json) {
        return new JdbcPropositionRepository(jdbc, transactions, json);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LOCKS, value = "jdbc")
    ContextLocks jdbcContextLocks(JdbcClient jdbc, TransactionTemplate transactions) {
        return new JdbcContextLocks(jdbc, transactions);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "jdbc")
    ImprovementStore jdbcImprovementStore(JdbcClient jdbc, TransactionTemplate transactions) {
        return new JdbcImprovementStore(jdbc, transactions);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EPISODES, value = "jdbc")
    EpisodeRepository jdbcEpisodeRepository(JdbcClient jdbc, JsonMapper json) {
        return new JdbcEpisodeRepository(jdbc, json);
    }
}
