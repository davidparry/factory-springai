package com.davidparry.factory.adapter.redis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * Redis propositions: a shared index maps each DICE proposition's id to its context, and each
 * context keeps, under its hash tag, a hash of its propositions as JSON documents and a hash of their
 * embeddings as Base64. A context's two hashes are written together by one script.
 */
public final class RedisPropositions extends StoredPropositionRepository {

    /** KEYS: documents, embeddings. ARGV: id, document, embedding or '' for none. */
    private static final RedisScript<Long> PUT = RedisScript.of("""
            redis.call('HSET', KEYS[1], ARGV[1], ARGV[2])
            if ARGV[3] == '' then
                redis.call('HDEL', KEYS[2], ARGV[1])
            else
                redis.call('HSET', KEYS[2], ARGV[1], ARGV[3])
            end
            return 1
            """, Long.class);

    /** KEYS: documents, embeddings. ARGV: id. Replies the document and the embedding. */
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> ONE = RedisScript.of("""
            return {redis.call('HGET', KEYS[1], ARGV[1]), redis.call('HGET', KEYS[2], ARGV[1])}
            """, List.class);

    /** KEYS: documents, embeddings. Replies every id and document, then every id and embedding. */
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> ALL = RedisScript.of("""
            return {redis.call('HGETALL', KEYS[1]), redis.call('HGETALL', KEYS[2])}
            """, List.class);

    /** KEYS: documents, embeddings. ARGV: id. Replies how many documents it removed. */
    private static final RedisScript<Long> REMOVE = RedisScript.of("""
            redis.call('HDEL', KEYS[2], ARGV[1])
            return redis.call('HDEL', KEYS[1], ARGV[1])
            """, Long.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    public RedisPropositions(StringRedisTemplate redis, String keyPrefix, EmbeddingService embeddings) {
        super(embeddings);
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
    }

    @Override
    protected void put(Proposition proposition, float[] embedding) {
        String id = proposition.getId();
        String context = proposition.getContextIdValue();
        Object filed = this.redis.opsForHash().get(index(), id);
        String vector = PropositionCodec.vector(embedding);
        this.redis.execute(PUT, keys(context), id, PropositionCodec.write(proposition), vector == null ? "" : vector);
        this.redis.opsForHash().put(index(), id, context);
        if (filed != null && !filed.toString().equals(context)) {
            this.redis.execute(REMOVE, keys(filed.toString()), id);
        }
    }

    @Override
    protected Optional<Stored> get(String id) {
        Object context = this.redis.opsForHash().get(index(), id);
        if (context == null) {
            return Optional.empty();
        }
        List<?> stored = this.redis.execute(ONE, keys(context.toString()), id);
        if (stored == null || stored.isEmpty() || stored.get(0) == null) {
            return Optional.empty();
        }
        return Optional.of(new Stored(PropositionCodec.read(stored.get(0).toString()),
                PropositionCodec.vector(stored.size() > 1 && stored.get(1) != null ? stored.get(1).toString() : null)));
    }

    @Override
    protected List<Stored> all() {
        List<Stored> all = new ArrayList<>();
        this.redis.opsForHash().values(index()).stream().map(Object::toString).distinct()
                .forEach(context -> all.addAll(inContext(context)));
        return all;
    }

    @Override
    protected List<Stored> inContext(String context) {
        List<?> stored = this.redis.execute(ALL, keys(context));
        if (stored == null || stored.isEmpty()) {
            return List.of();
        }
        Map<String, String> documents = pairs(stored.get(0));
        Map<String, String> embeddings = stored.size() > 1 ? pairs(stored.get(1)) : Map.of();
        return documents.entrySet().stream()
                .map(entry -> new Stored(PropositionCodec.read(entry.getValue()),
                        PropositionCodec.vector(embeddings.get(entry.getKey()))))
                .toList();
    }

    @Override
    protected boolean remove(String id) {
        Object context = this.redis.opsForHash().get(index(), id);
        if (context == null) {
            return false;
        }
        Long removed = this.redis.execute(REMOVE, keys(context.toString()), id);
        this.redis.opsForHash().delete(index(), id);
        return removed != null && removed > 0;
    }

    @Override
    protected int size() {
        return Math.toIntExact(this.redis.opsForHash().size(index()));
    }

    private List<String> keys(String context) {
        return List.of(this.keys.tagged("propositions", context, "propositions"),
                this.keys.tagged("propositions", context, "embeddings"));
    }

    private String index() {
        return this.keys.shared("propositions", "index");
    }

    /** A reply of HGETALL, a flat list of fields and values, as a map. */
    private static Map<String, String> pairs(Object reply) {
        List<?> flat = reply instanceof List<?> list ? list : List.of();
        Map<String, String> pairs = new LinkedHashMap<>();
        for (int i = 0; i + 1 < flat.size(); i += 2) {
            pairs.put(flat.get(i).toString(), flat.get(i + 1).toString());
        }
        return pairs;
    }
}
