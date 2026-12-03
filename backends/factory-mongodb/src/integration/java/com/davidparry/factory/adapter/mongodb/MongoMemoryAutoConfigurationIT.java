package com.davidparry.factory.adapter.mongodb;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration;
import org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.TransactionManager;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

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
        this.contexts.withPropertyValues("factory.memory.backend=mongodb").run(context -> {
            assertThat(context.getBean(AgentProcessSnapshotStore.class)).isInstanceOf(CheckedSnapshots.class);
            assertThat(context.getBean(SnapshotIndex.class)).isSameAs(context.getBean(CheckedSnapshots.class));
            assertThat(context.getBean(ContextRepository.class)).isInstanceOf(CheckedContexts.class);
            assertThat(context.getBean(PropositionRepository.class)).isInstanceOf(MongoPropositions.class);
            assertThat(context).doesNotHaveBean(TransactionManager.class);
            ContextRepository contexts = context.getBean(ContextRepository.class);
            String id = "mongodb-config-" + UUID.randomUUID();
            contexts.createWithId(id);
            assertThat(contexts.findById(id)).isNotNull();
        });
    }

    @Test
    void onePartOnMongoLeavesTheOthersToTheirBackends() {
        this.contexts.withPropertyValues("factory.memory.board.backend=mongodb").run(context -> assertThat(context)
                .hasSingleBean(CheckedSnapshots.class)
                .doesNotHaveBean(ContextRepository.class)
                .doesNotHaveBean(PropositionRepository.class));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(MongoMemoryCollections.class)
                .doesNotHaveBean(AgentProcessSnapshotStore.class));
    }

    @Configuration(proxyBeanMethods = false)
    static class CoreBeans {

        @Bean
        ContextCodec contextCodec() {
            return new ContextCodec(JsonMapper.builder().build());
        }

        @Bean
        LongTermEmbeddings longTermEmbeddings() {
            return LongTermEmbeddings.none();
        }
    }
}
