package com.davidparry.factory.adapter.jdbc;

import java.time.Clock;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.backend.BackendComponent;

import static org.assertj.core.api.Assertions.assertThat;

/** The module descriptor and the configuration that builds each Postgres adapter. */
class JdbcModuleTest {

    @Test
    void jdbcServesMemoryPartsTheImprovementReplayAndEpisodes() {
        JdbcModule module = new JdbcModule();

        assertThat(module.name()).isEqualTo("jdbc");
        assertThat(module.backends(BackendComponent.BOARD)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.CONTEXT)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.LONG_TERM)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.LOCKS)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.IMPROVEMENT)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.EPISODES)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.SECRETS)).isEmpty();
        assertThat(module.autoConfigurations()).anyMatch(name -> name.contains("flyway"));
    }

    @Test
    void theAutoConfigurationBuildsEachAdapter() {
        DataSource dataSource = new DriverManagerDataSource("jdbc:postgresql://localhost:1/factory", "factory", "factory");
        JdbcClient jdbc = JdbcClient.create(dataSource);
        TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        JdbcMemoryAutoConfiguration configuration = new JdbcMemoryAutoConfiguration();

        assertThat(configuration.jdbcMemoryStore(jdbc, transactions, Clock.systemUTC())).isNotNull();
        assertThat(configuration.jdbcContextRepository(jdbc, transactions)).isNotNull();
        assertThat(configuration.jdbcPropositionRepository(jdbc, transactions, JsonMapper.builder().build())).isNotNull();
        assertThat(configuration.jdbcContextLocks(jdbc, transactions)).isNotNull();
        assertThat(configuration.jdbcImprovementStore(jdbc, transactions)).isNotNull();
        assertThat(configuration.jdbcEpisodeRepository(jdbc, JsonMapper.builder().build())).isNotNull();
    }
}
