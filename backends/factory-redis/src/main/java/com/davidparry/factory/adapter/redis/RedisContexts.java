package com.davidparry.factory.adapter.redis;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

/**
 * Redis contexts: each context is one hash under its hash tag, holding its version and its objects
 * as one JSON array. A factory context is saved by a script only while the stored version is still
 * the one it was read at; any other context is saved over whatever is stored.
 */
public final class RedisContexts implements ContextRepository {

    /** ARGV: the expected version, 0 for none stored, then the objects. Replies the stored version, or -1. */
    private static final RedisScript<Long> SAVE = RedisScript.of("""
            local current = tonumber(redis.call('HGET', KEYS[1], 'version') or '0')
            if current ~= tonumber(ARGV[1]) then
                return -1
            end
            redis.call('HSET', KEYS[1], 'version', current + 1, 'objects', ARGV[2])
            return current + 1
            """, Long.class);

    /** ARGV: the objects. Replies the stored version. */
    private static final RedisScript<Long> OVERWRITE = RedisScript.of("""
            local version = redis.call('HINCRBY', KEYS[1], 'version', 1)
            redis.call('HSET', KEYS[1], 'objects', ARGV[1])
            return version
            """, Long.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    private final ContextCodec codec;

    public RedisContexts(StringRedisTemplate redis, String keyPrefix, ContextCodec codec) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Context create() {
        return createWithId(UUID.randomUUID().toString());
    }

    @Override
    public Context createWithId(String id) {
        Objects.requireNonNull(id, "id");
        FactoryContext empty = FactoryContext.empty(id);
        Long stored = this.redis.execute(SAVE, List.of(key(id)), "0", this.codec.writeObjects(empty));
        if (stored == null || stored < 0) {
            throw new ContextConflictException(id, 0);
        }
        return new FactoryContext(id, stored, List.of());
    }

    @Override
    public Context save(Context context) {
        Objects.requireNonNull(context, "context");
        String objects = this.codec.writeObjects(context);
        if (!(context instanceof FactoryContext factory)) {
            Long stored = this.redis.execute(OVERWRITE, List.of(key(context.getId())), objects);
            return new FactoryContext(context.getId(), stored == null ? 1 : stored, context.getObjects());
        }
        Long stored = this.redis.execute(SAVE, List.of(key(factory.getId())), Long.toString(factory.version()),
                objects);
        if (stored == null || stored < 0) {
            throw new ContextConflictException(factory.getId(), factory.version());
        }
        return factory.saved();
    }

    @Override
    public Context findById(String id) {
        Objects.requireNonNull(id, "id");
        List<Object> fields = this.redis.opsForHash().multiGet(key(id), List.<Object>of("version", "objects"));
        if (fields == null || fields.get(0) == null || fields.get(1) == null) {
            return null;
        }
        return this.codec.readObjects(id, Long.parseLong(fields.get(0).toString()), fields.get(1).toString());
    }

    @Override
    public void delete(Context context) {
        Objects.requireNonNull(context, "context");
        this.redis.delete(key(context.getId()));
    }

    private String key(String id) {
        return this.keys.tagged("context", id, "document");
    }
}
