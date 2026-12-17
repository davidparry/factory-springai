package com.davidparry.factory.adapter.redis;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.FactoryModules;

import static org.assertj.core.api.Assertions.assertThat;

class RedisModuleTest {

    private final FactoryModules modules = FactoryModules.load(getClass().getClassLoader());

    @Test
    void theModuleIsFoundOnTheClasspath() {
        assertThat(this.modules.names()).contains("redis");
    }

    @Test
    void itServesEveryMemoryPartAndSpendButNoMessaging() {
        for (BackendComponent component : Set.of(BackendComponent.BOARD, BackendComponent.CONTEXT,
                BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.SPEND, BackendComponent.EPISODES)) {
            assertThat(this.modules.backends(component)).as(component.name()).contains("redis");
        }
        assertThat(this.modules.backends(BackendComponent.MESSAGES)).doesNotContain("redis");
        assertThat(this.modules.backends(BackendComponent.EVENTS)).doesNotContain("redis");
    }

    @Test
    void bootsRedisClientIsLeftOutUntilAComponentUsesRedis() {
        String boot = "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration";
        String health = "org.springframework.boot.data.redis.autoconfigure.health.DataRedisHealthContributorAutoConfiguration";
        assertThat(this.modules.wanted(boot, Set.of("memory", "local"))).isFalse();
        assertThat(this.modules.wanted(health, Set.of("memory", "local"))).isFalse();
        assertThat(this.modules.wanted(boot, Set.of("memory", "redis"))).isTrue();
    }
}
