package com.davidparry.factory.adapter.jdbc;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.backend.BackendComponent;

import static org.assertj.core.api.Assertions.assertThat;

/** The module descriptor and the configuration that builds each Postgres adapter. */
class JdbcModuleTest {

    @Test
    void jdbcServesMemoryPartsAndTheImprovementReplay() {
        JdbcModule module = new JdbcModule();

        assertThat(module.name()).isEqualTo("jdbc");
        assertThat(module.backends(BackendComponent.BOARD)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.CONTEXT)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.LONG_TERM)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.IMPROVEMENT)).containsExactly("jdbc");
        assertThat(module.backends(BackendComponent.SECRETS)).isEmpty();
        assertThat(module.autoConfigurations()).anyMatch(name -> name.contains("flyway"))
            .anyMatch(name -> name.startsWith("com.embabel.agent.autoconfigure.jdbc"));
    }

    @Test
    void theAutoConfigurationBuildsEachAdapter() {
        DataSource dataSource = new DriverManagerDataSource("jdbc:postgresql://localhost:1/factory", "factory", "factory");
        JdbcClient jdbc = JdbcClient.create(dataSource);
        TransactionTemplate transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        JdbcMemoryAutoConfiguration configuration = new JdbcMemoryAutoConfiguration();

        assertThat(configuration.jdbcSnapshots(new JdbcTemplate(dataSource), jdbc)).isNotNull();
        assertThat(configuration.jdbcContexts(jdbc, new ContextCodec(JsonMapper.builder().build()))).isNotNull();
        assertThat(configuration.jdbcPropositions(jdbc, LongTermEmbeddings.none())).isInstanceOf(JdbcPropositions.class);
        assertThat(configuration.jdbcImprovementStore(jdbc, transactions)).isNotNull();
    }
}
