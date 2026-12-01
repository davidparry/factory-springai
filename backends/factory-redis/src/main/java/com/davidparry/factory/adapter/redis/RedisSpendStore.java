package com.davidparry.factory.adapter.redis;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;

import com.davidparry.factory.adapter.llm.SpendStore;

/**
 * Token spend in one sorted set per key, scored by the moment in milliseconds. Each member ends in
 * a random id, so processes recording the same spend at the same moment keep both.
 */
public final class RedisSpendStore implements SpendStore {

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    public RedisSpendStore(StringRedisTemplate redis, String keyPrefix) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
    }

    @Override
    public void add(String key, Instant at, long tokens, long costMicros) {
        long millis = at.toEpochMilli();
        this.redis.opsForZSet().add(key(key), "%d:%d:%d:%s".formatted(millis, tokens, costMicros, UUID.randomUUID()),
                millis);
    }

    @Override
    public List<Entry> since(String key, Instant since) {
        Set<String> members = this.redis.opsForZSet().rangeByScore(key(key), since.toEpochMilli(),
                Double.POSITIVE_INFINITY);
        if (members == null) {
            return List.of();
        }
        return members.stream().map(RedisSpendStore::entry).toList();
    }

    private String key(String key) {
        return this.keys.tagged("spend", key, "entries");
    }

    private static Entry entry(String member) {
        String[] parts = member.split(":", 4);
        return new Entry(Instant.ofEpochMilli(Long.parseLong(parts[0])), Long.parseLong(parts[1]),
                Long.parseLong(parts[2]));
    }
}
