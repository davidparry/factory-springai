package com.davidparry.factory.adapter.redis;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * The Redis adapters for each part whose backend is {@code redis}, on the
 * {@code StringRedisTemplate} and {@code RedisConnectionFactory} Boot builds from
 * {@code spring.data.redis.*}. A {@link RedisPersistenceCheck} also warns at startup if Redis says
 * append-only persistence is off.
 */
@AutoConfiguration(after = DataRedisAutoConfiguration.class)
@ConditionalOnBackend("redis")
@EnableConfigurationProperties(RedisBackendProperties.class)
public class RedisMemoryAutoConfiguration {

    @Bean
    RedisPersistenceCheck redisPersistenceCheck(StringRedisTemplate redis) {
        return new RedisPersistenceCheck(redis);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "redis")
    MemoryStore redisMemoryStore(StringRedisTemplate redis, RedisBackendProperties properties, Clock clock) {
        return new RedisMemoryStore(redis, properties.getKeyPrefix(), clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "redis")
    ContextRepository redisContextRepository(StringRedisTemplate redis, RedisBackendProperties properties) {
        return new RedisContextRepository(redis, properties.getKeyPrefix());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "redis")
    PropositionRepository redisPropositionRepository(StringRedisTemplate redis, RedisBackendProperties properties) {
        return new RedisPropositionRepository(redis, properties.getKeyPrefix());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EPISODES, value = "redis")
    EpisodeRepository redisEpisodeRepository(StringRedisTemplate redis, RedisBackendProperties properties) {
        return new RedisEpisodeRepository(redis, properties.getKeyPrefix());
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.LOCKS, value = "redis")
    RedisContextLocks redisContextLocks(RedisConnectionFactory connections, RedisBackendProperties properties) {
        return new RedisContextLocks(connections, properties.getKeyPrefix(), properties.getLockLease());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "redis")
    SpendStore redisSpendStore(StringRedisTemplate redis, RedisBackendProperties properties) {
        return new RedisSpendStore(redis, properties.getKeyPrefix());
    }
}
