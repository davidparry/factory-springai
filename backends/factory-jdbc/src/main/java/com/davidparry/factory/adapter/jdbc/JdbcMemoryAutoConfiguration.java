package com.davidparry.factory.adapter.jdbc;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

import com.embabel.agent.jdbc.JdbcAgentProcessSnapshotStore;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.improvement.ImprovementStore;

/**
 * The Postgres adapters for each memory part whose backend is {@code jdbc}, on the
 * {@link JdbcClient} and {@link TransactionTemplate} Boot builds from {@code spring.datasource.*}.
 * Runs are kept by Embabel's {@link JdbcAgentProcessSnapshotStore} in the table its schema names,
 * and long-term memory as DICE propositions. Boot runs the Flyway migrations before any
 * {@code JdbcClient} is handed out, so these repositories never see a missing table.
 */
@AutoConfiguration
@ConditionalOnBackend("jdbc")
public class JdbcMemoryAutoConfiguration {

    /** Runs' snapshots, which Embabel restores a run from, and the index of those waiting. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "jdbc")
    CheckedSnapshots jdbcSnapshots(JdbcTemplate template, JdbcClient jdbc) {
        return new CheckedSnapshots(new JdbcAgentProcessSnapshotStore(template), new JdbcSnapshotIndex(jdbc));
    }

    @Bean
    @Primary
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "jdbc")
    ContextRepository jdbcContexts(JdbcClient jdbc, ContextCodec codec) {
        return new CheckedContexts(new JdbcContexts(jdbc, codec));
    }

    /** Long-term memory's DICE propositions, embedded with Embabel's default embedding model. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "jdbc")
    PropositionRepository jdbcPropositions(JdbcClient jdbc, LongTermEmbeddings embeddings) {
        return new JdbcPropositions(jdbc, embeddings.service());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "jdbc")
    ImprovementStore jdbcImprovementStore(JdbcClient jdbc, TransactionTemplate transactions) {
        return new JdbcImprovementStore(jdbc, transactions);
    }
}
