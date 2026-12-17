package com.davidparry.factory.config;

import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.davidparry.factory.adapter.jdbc.JdbcContextRepository;
import com.davidparry.factory.adapter.jdbc.JdbcEpisodeRepository;
import com.davidparry.factory.adapter.jdbc.JdbcPropositionRepository;
import com.davidparry.factory.adapter.memory.ObservedMemoryStore;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.TestImages;
import com.davidparry.factory.testsupport.Unreachable;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The jdbc profile on Boot's own JDBC stack: the pooled DataSource comes from the service
 * connection, Boot's Flyway applies the migrations, and every memory port, episodes too, gets its
 * Postgres adapter.
 */
@SpringBootTest
@ActiveProfiles({ "local", "jdbc" })
@Testcontainers
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class JdbcProfileIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(TestImages.POSTGRES);

    @DynamicPropertySource
    static void noProviderAnswers(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.openai.base-url", Unreachable::baseUrl);
        registry.add("spring.ai.anthropic.base-url", Unreachable::baseUrl);
        registry.add("spring.ai.ollama.base-url", Unreachable::baseUrl);
    }

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private ContextRepository contexts;

    @Autowired
    private PropositionRepository propositions;

    @Autowired
    private EpisodeRepository episodes;

    @Test
    void bootsOnBootsPoolAndMigrations() {
        assertThat(this.dataSource).isInstanceOf(HikariDataSource.class);
        assertThat(this.flyway.info().applied()).extracting(MigrationInfo::getScript)
                .contains("V1__memory.sql", "V2__memory_provenance.sql", "V3__episodes.sql");
        assertThat(this.contexts).isInstanceOf(JdbcContextRepository.class);
        assertThat(this.propositions).isInstanceOf(JdbcPropositionRepository.class);
        assertThat(this.memory).isInstanceOf(ObservedMemoryStore.class);
        assertThat(this.episodes).isInstanceOf(JdbcEpisodeRepository.class);
    }

    @Test
    void aBoardWriteLandsInPostgres() {
        WorkId work = new WorkId("jdbc-profile");

        this.memory.append(work, 0, Producer.agent("readiness"),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "qa", "{\"question\":\"Which region?\"}")));

        assertThat(this.jdbc.sql("SELECT count(*) FROM memory_entry WHERE work_id = ?")
                .param(work.value())
                .query(Long.class)
                .single()).isEqualTo(1L);
        assertThat(this.memory.head(work)).isPositive();
    }
}
