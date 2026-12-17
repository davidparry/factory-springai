package com.davidparry.factory.adapter.redis;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.llm.SpendStore;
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
        this.contexts.withPropertyValues("factory.memory.backend=redis", "factory.memory.episodes.backend=redis",
                "factory.spend.backend=redis", "factory.redis.key-prefix=configured", "factory.redis.lock-lease=10s")
                .run(context -> {
                    assertThat(context.getBean(MemoryStore.class)).isInstanceOf(RedisMemoryStore.class);
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(RedisContextRepository.class);
                    assertThat(context.getBean(PropositionRepository.class))
                            .isInstanceOf(RedisPropositionRepository.class);
                    assertThat(context.getBean(EpisodeRepository.class)).isInstanceOf(RedisEpisodeRepository.class);
                    assertThat(context.getBean(ContextLocks.class)).isInstanceOf(RedisContextLocks.class);
                    assertThat(context.getBean(SpendStore.class)).isInstanceOf(RedisSpendStore.class);
                    assertThat(context).hasSingleBean(RedisPersistenceCheck.class);
                    assertThat(context.getBean(RedisBackendProperties.class).getLockLease()).hasSeconds(10);

                    context.getBean(MemoryStore.class).append(new WorkId("redis-config"), 0, Producer.human(),
                            List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")));
                    assertThat(RedisServer.template().hasKey("configured:board:{redis-config}:head")).isTrue();
                });
    }

    @Test
    void onePartOnRedisLeavesTheOthersToTheirBackends() {
        this.contexts.withPropertyValues("factory.memory.locks.backend=redis").run(context -> assertThat(context)
                .hasSingleBean(RedisContextLocks.class)
                .doesNotHaveBean(MemoryStore.class)
                .doesNotHaveBean(ContextRepository.class)
                .doesNotHaveBean(PropositionRepository.class)
                .doesNotHaveBean(EpisodeRepository.class)
                .doesNotHaveBean(SpendStore.class));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(RedisBackendProperties.class)
                .doesNotHaveBean(RedisPersistenceCheck.class)
                .doesNotHaveBean(MemoryStore.class)
                .doesNotHaveBean(ContextLocks.class));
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
        Clock clock() {
            return Clock.systemUTC();
        }
    }
}
