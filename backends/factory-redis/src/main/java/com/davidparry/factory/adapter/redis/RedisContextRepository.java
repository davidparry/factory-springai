package com.davidparry.factory.adapter.redis;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

/**
 * Redis contexts: each context keeps a marker, a list of its entries, a hash of its bindings and a
 * set of its entries' content keys, all under the context's hash tag. A save replaces the entries
 * and bindings in one script, so the last of two concurrent saves wins; {@link #addEntries} only
 * appends, skipping any entry whose content key is already in the set. Nothing is dropped to a
 * window size.
 */
public final class RedisContextRepository implements ContextRepository {

    /** ARGV: the entry count, then a content key and entry per entry, then a name and entry per binding. */
    private static final RedisScript<Long> SAVE = RedisScript.of("""
            redis.call('SET', KEYS[1], '1')
            redis.call('DEL', KEYS[2], KEYS[3], KEYS[4])
            local entries = tonumber(ARGV[1])
            for i = 0, entries - 1 do
                redis.call('SADD', KEYS[4], ARGV[2 + 2 * i])
                redis.call('RPUSH', KEYS[2], ARGV[3 + 2 * i])
            end
            for i = 2 + 2 * entries, #ARGV, 2 do
                redis.call('HSET', KEYS[3], ARGV[i], ARGV[i + 1])
            end
            return entries
            """, Long.class);

    /** ARGV: a content key and entry per entry. Replies how many were added. */
    private static final RedisScript<Long> ADD = RedisScript.of("""
            redis.call('SET', KEYS[1], '1')
            local added = 0
            for i = 1, #ARGV, 2 do
                if redis.call('SADD', KEYS[3], ARGV[i]) == 1 then
                    redis.call('RPUSH', KEYS[2], ARGV[i + 1])
                    added = added + 1
                end
            end
            return added
            """, Long.class);

    /** Replies {} for a context that is not stored, else {entries, bindings as name/entry pairs}. */
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> FIND = RedisScript.of("""
            if redis.call('EXISTS', KEYS[1]) == 0 then
                return {}
            end
            return {redis.call('LRANGE', KEYS[2], 0, -1), redis.call('HGETALL', KEYS[3])}
            """, List.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    public RedisContextRepository(StringRedisTemplate redis, String keyPrefix) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
    }

    @Override
    public MemoryContext create() {
        return createWithId(new ContextId(UUID.randomUUID().toString()));
    }

    @Override
    public MemoryContext createWithId(ContextId id) {
        Objects.requireNonNull(id, "id");
        Boolean created;
        try {
            created = this.redis.opsForValue().setIfAbsent(key(id, "marker"), "1");
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        if (!Boolean.TRUE.equals(created)) {
            throw new IllegalStateException("A memory context with id " + id + " already exists");
        }
        return new MemoryContext(id);
    }

    @Override
    public MemoryContext save(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        List<String> args = new ArrayList<>();
        args.add(Integer.toString(context.entries().size()));
        for (ContextEntry entry : context.entries()) {
            args.add(MemoryDocuments.contentKey(entry));
            args.add(RedisDocuments.write(MemoryDocuments.contextEntry(entry)));
        }
        for (Map.Entry<String, ContextEntry> binding : context.bindings().entrySet()) {
            args.add(binding.getKey());
            args.add(RedisDocuments.write(MemoryDocuments.contextEntry(binding.getValue())));
        }
        try {
            this.redis.execute(SAVE, allKeys(context.id()), args.toArray());
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be written", context.id(), ex);
        }
        return context;
    }

    @Override
    public int addEntries(ContextId id, List<ContextEntry> entries) {
        Objects.requireNonNull(id, "id");
        List<String> args = new ArrayList<>();
        for (ContextEntry entry : List.copyOf(entries)) {
            args.add(MemoryDocuments.contentKey(entry));
            args.add(RedisDocuments.write(MemoryDocuments.contextEntry(entry)));
        }
        try {
            Long added = this.redis.execute(ADD, List.of(key(id, "marker"), key(id, "entries"), key(id, "contents")),
                    args.toArray());
            return added == null ? 0 : added.intValue();
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
    }

    @Override
    public Optional<MemoryContext> findById(ContextId id) {
        Objects.requireNonNull(id, "id");
        List<?> reply;
        try {
            reply = this.redis.execute(FIND, List.of(key(id, "marker"), key(id, "entries"), key(id, "bindings")));
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be read", id, ex);
        }
        if (reply == null || reply.isEmpty()) {
            return Optional.empty();
        }
        MemoryContext context = new MemoryContext(id);
        RedisDocuments.texts(reply.get(0)).forEach(json -> context.add(entry(json)));
        List<String> bindings = RedisDocuments.texts(reply.get(1));
        for (int i = 0; i + 1 < bindings.size(); i += 2) {
            context.bind(bindings.get(i), entry(bindings.get(i + 1)));
        }
        return Optional.of(context);
    }

    @Override
    public void delete(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        try {
            this.redis.delete(allKeys(context.id()));
        }
        catch (DataAccessException ex) {
            throw failed("Memory context '%s' could not be written", context.id(), ex);
        }
    }

    private List<String> allKeys(ContextId id) {
        return List.of(key(id, "marker"), key(id, "entries"), key(id, "bindings"), key(id, "contents"));
    }

    private String key(ContextId id, String part) {
        return this.keys.tagged("context", id.value(), part);
    }

    private static ContextEntry entry(String json) {
        return MemoryDocuments.contextEntry(RedisDocuments.read(json));
    }

    private static IllegalStateException failed(String template, ContextId id, RuntimeException ex) {
        return new IllegalStateException(template.formatted(id), ex);
    }
}
