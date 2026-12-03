package com.davidparry.factory.adapter.redis;

import org.junit.jupiter.api.AfterAll;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.UnreachableBackendContract;

class RedisUnreachableIT extends UnreachableBackendContract {

    private static final LettuceConnectionFactory NOWHERE = RedisServer.unreachable();

    private static final StringRedisTemplate TEMPLATE = new StringRedisTemplate(NOWHERE);

    @AfterAll
    static void close() {
        NOWHERE.destroy();
    }

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return CheckedSnapshots.of(new RedisSnapshots(TEMPLATE, "factory"));
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new CheckedContexts(new RedisContexts(TEMPLATE, "factory", new ContextCodec(JsonMapper.builder().build())));
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new RedisPropositions(TEMPLATE, "factory", null);
    }
}
