package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration;
import org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.TransactionManager;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link MongoMemoryAutoConfiguration} after Boot's MongoDB auto-configuration: each memory part
 * on {@code mongodb} gets its adapter on the database Boot connects to, and the rest are left to
 * their own backends.
 */
class MongoMemoryAutoConfigurationIT {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CoreBeans.class)
            .withConfiguration(AutoConfigurations.of(MongoAutoConfiguration.class, DataMongoAutoConfiguration.class,
                    MongoMemoryAutoConfiguration.class))
            .withPropertyValues("spring.mongodb.uri=" + MongoServer.uri());

    @Test
    void everyMemoryPartOnMongoGetsItsAdapterAndNoTransactionManager() {
        this.contexts.withPropertyValues("factory.memory.backend=mongodb", "factory.memory.episodes.backend=mongodb",
                "factory.mongodb.lock-lease=10s")
                .run(context -> {
                    assertThat(context.getBean(MemoryStore.class)).isInstanceOf(MongoMemoryStore.class);
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(MongoContextRepository.class);
                    assertThat(context.getBean(PropositionRepository.class))
                            .isInstanceOf(MongoPropositionRepository.class);
                    assertThat(context.getBean(EpisodeRepository.class)).isInstanceOf(MongoEpisodeRepository.class);
                    assertThat(context.getBean(ContextLocks.class)).isInstanceOf(LeaseContextLocks.class);
                    assertThat(context).doesNotHaveBean(TransactionManager.class);
                    assertThat(context.getBean(MongoBackendProperties.class).getLockLease()).hasSeconds(10);

                    WorkId work = new WorkId("mongodb-config");
                    MemoryStore board = context.getBean(MemoryStore.class);
                    board.append(work, board.head(work), Producer.human(),
                            List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")));
                    assertThat(board.history(work)).isNotEmpty();
                });
    }

    @Test
    void onePartOnMongoLeavesTheOthersToTheirBackends() {
        this.contexts.withPropertyValues("factory.memory.board.backend=mongodb").run(context -> assertThat(context)
                .hasSingleBean(MongoMemoryStore.class)
                .doesNotHaveBean(ContextRepository.class)
                .doesNotHaveBean(PropositionRepository.class)
                .doesNotHaveBean(ContextLocks.class)
                .doesNotHaveBean(EpisodeRepository.class));
    }

    @Test
    void episodesOnMongoAloneGetTheirAdapter() {
        this.contexts.withPropertyValues("factory.memory.episodes.backend=mongodb").run(context -> assertThat(context)
                .hasSingleBean(MongoEpisodeRepository.class)
                .doesNotHaveBean(MemoryStore.class)
                .doesNotHaveBean(PropositionRepository.class));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(MongoBackendProperties.class)
                .doesNotHaveBean(MongoMemoryCollections.class)
                .doesNotHaveBean(MemoryStore.class));
    }

    @Configuration(proxyBeanMethods = false)
    static class CoreBeans {

        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }
}
