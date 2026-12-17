package com.davidparry.factory.adapter.redis;

import java.time.Clock;

import org.junit.jupiter.api.AfterAll;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.davidparry.factory.contract.UnreachableBackendContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

class RedisUnreachableIT extends UnreachableBackendContract {

    private static final LettuceConnectionFactory NOWHERE = RedisServer.unreachable();

    private static final StringRedisTemplate TEMPLATE = new StringRedisTemplate(NOWHERE);

    @AfterAll
    static void close() {
        NOWHERE.destroy();
    }

    @Override
    protected MemoryStore unreachableMemoryStore() {
        return new RedisMemoryStore(TEMPLATE, "factory", Clock.systemUTC());
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new RedisContextRepository(TEMPLATE, "factory");
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new RedisPropositionRepository(TEMPLATE, "factory");
    }

    @Override
    protected EpisodeRepository unreachableEpisodes() {
        return new RedisEpisodeRepository(TEMPLATE, "factory");
    }
}
