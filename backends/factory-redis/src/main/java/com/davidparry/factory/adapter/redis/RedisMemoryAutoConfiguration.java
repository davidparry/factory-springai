package com.davidparry.factory.adapter.redis;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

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

    /** Runs' snapshots, which Embabel restores a run from, and the index of those waiting. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "redis")
    CheckedSnapshots redisSnapshots(StringRedisTemplate redis, RedisBackendProperties properties) {
        return CheckedSnapshots.of(new RedisSnapshots(redis, properties.getKeyPrefix()));
    }

    @Bean
    @Primary
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "redis")
    ContextRepository redisContexts(StringRedisTemplate redis, RedisBackendProperties properties,
            ContextCodec codec) {
        return new CheckedContexts(new RedisContexts(redis, properties.getKeyPrefix(), codec));
    }

    /** Long-term memory's DICE propositions, embedded with Embabel's default embedding model. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "redis")
    PropositionRepository redisPropositions(StringRedisTemplate redis, RedisBackendProperties properties,
            LongTermEmbeddings embeddings) {
        return new RedisPropositions(redis, properties.getKeyPrefix(), embeddings.service());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "redis")
    SpendStore redisSpendStore(StringRedisTemplate redis, RedisBackendProperties properties) {
        return new RedisSpendStore(redis, properties.getKeyPrefix());
    }
}
