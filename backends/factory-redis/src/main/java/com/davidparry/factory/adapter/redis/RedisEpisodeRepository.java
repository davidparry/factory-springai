package com.davidparry.factory.adapter.redis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

/**
 * Redis episodes. Each partition keeps, under its hash tag, a hash of its episodes by id and a sorted
 * set of their recency keys, all with one score, so the set orders them as text: newest first. One
 * script adds an episode to both unless the hash holds its id already, so recording one again adds
 * nothing, and every key in the set has its episode in the hash.
 */
public final class RedisEpisodeRepository implements EpisodeRepository {

    /** KEYS: episodes, recency. ARGV: id, episode, recency key. Replies 1 once added, 0 when the id is kept. */
    private static final RedisScript<Long> RECORD = RedisScript.of("""
            if redis.call('HSETNX', KEYS[1], ARGV[1], ARGV[2]) == 0 then
                return 0
            end
            redis.call('ZADD', KEYS[2], 0, ARGV[3])
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    public RedisEpisodeRepository(StringRedisTemplate redis, String keyPrefix) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
    }

    @Override
    public boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        Map<String, Object> fields = MemoryDocuments.episode(episode);
        String partition = (String) fields.get("partition");
        try {
            return this.redis.execute(RECORD, List.of(key(partition, "episodes"), key(partition, "recency")),
                    episode.id(), RedisDocuments.write(fields), (String) fields.get("recencyKey")) == 1;
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("The episode of step '%s' of work '%s' could not be written"
                    .formatted(episode.step().value(), episode.work().value()), ex);
        }
    }

    @Override
    public List<Episode> query(EpisodeQuery query) {
        Objects.requireNonNull(query, "query");
        String partition = MemoryDocuments.episodePartition(query);
        List<String> documents;
        try {
            Set<String> newest = this.redis.opsForZSet().range(key(partition, "recency"), 0, query.limit() - 1);
            if (newest.isEmpty()) {
                return List.of();
            }
            List<String> ids = newest.stream().map(recency -> recency.substring(recency.indexOf('|') + 1)).toList();
            documents = this.redis.<String, String>opsForHash().multiGet(key(partition, "episodes"), ids);
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException(
                    "The episodes of agent '%s' could not be read".formatted(query.agent().value()), ex);
        }
        List<Episode> episodes = new ArrayList<>(documents.size());
        for (String json : documents) {
            episodes.add(MemoryDocuments.episode(RedisDocuments.read(json)));
        }
        return episodes;
    }

    private String key(String partition, String part) {
        return this.keys.tagged("episodes", partition, part);
    }
}
