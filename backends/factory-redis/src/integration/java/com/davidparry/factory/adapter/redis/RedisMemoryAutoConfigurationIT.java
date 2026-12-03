package com.davidparry.factory.adapter.redis;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.SnapshotIndex;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link RedisMemoryAutoConfiguration} after Boot's Redis auto-configuration: each part on
 * {@code redis} gets its adapter on the template Boot builds, and the rest are left to their own
 * backends.
 */
class RedisMemoryAutoConfigurationIT {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CoreBeans.class)
            .withConfiguration(AutoConfigurations.of(DataRedisAutoConfiguration.class, RedisMemoryAutoConfiguration.class))
            .withPropertyValues("spring.data.redis.host=" + RedisServer.host(),
                    "spring.data.redis.port=" + RedisServer.port());

    @Test
    void everyPartOnRedisGetsItsAdapterUnderTheConfiguredPrefix() {
        this.contexts.withPropertyValues("factory.memory.backend=redis", "factory.spend.backend=redis",
                "factory.redis.key-prefix=configured")
                .run(context -> {
                    assertThat(context.getBean(AgentProcessSnapshotStore.class)).isInstanceOf(CheckedSnapshots.class);
                    assertThat(context.getBean(SnapshotIndex.class)).isSameAs(context.getBean(CheckedSnapshots.class));
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(CheckedContexts.class);
                    assertThat(context.getBean(PropositionRepository.class)).isInstanceOf(RedisPropositions.class);
                    assertThat(context.getBean(SpendStore.class)).isInstanceOf(RedisSpendStore.class);
                    assertThat(context).hasSingleBean(RedisPersistenceCheck.class);
                    context.getBean(ContextRepository.class).createWithId("redis-config");
                    assertThat(RedisServer.template().hasKey("configured:context:{redis-config}:document")).isTrue();
                });
    }

    @Test
    void onePartOnRedisLeavesTheOthersToTheirBackends() {
        this.contexts.withPropertyValues("factory.memory.context.backend=redis").run(context -> assertThat(context)
                .hasSingleBean(ContextRepository.class)
                .doesNotHaveBean(AgentProcessSnapshotStore.class)
                .doesNotHaveBean(PropositionRepository.class)
                .doesNotHaveBean(SpendStore.class));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(RedisBackendProperties.class)
                .doesNotHaveBean(RedisPersistenceCheck.class)
                .doesNotHaveBean(AgentProcessSnapshotStore.class)
                .doesNotHaveBean(ContextRepository.class));
    }

    @Test
    void theStartupCheckTellsWhetherRedisKeepsItsData() {
        this.contexts.withPropertyValues("factory.memory.board.backend=redis").run(context -> {
            RedisPersistenceCheck check = context.getBean(RedisPersistenceCheck.class);
            assertThat(check.check()).as("the image runs without append-only persistence").isTrue();
            RedisServer.config("appendonly", "yes");
            try {
                assertThat(check.check()).isFalse();
            }
            finally {
                RedisServer.config("appendonly", "no");
            }
        });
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
