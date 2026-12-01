package com.davidparry.factory.adapter.redis;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Redis board: each work keeps a head, a hash of its entries by sequence and a set of the hidden
 * sequences, all under the work's hash tag. Appends and hides are Lua scripts that check the head
 * first, so a writer that did not pass the head it read is refused and nothing is stored.
 */
public final class RedisMemoryStore implements MemoryStore {

    /** Replies {1, head} once written, or {0, head} when the head moved. */
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> APPEND = RedisScript.of("""
            local head = tonumber(redis.call('GET', KEYS[1]) or '0')
            if head ~= tonumber(ARGV[1]) then
                return {0, head}
            end
            for i = 2, #ARGV do
                redis.call('HSET', KEYS[2], tostring(head + i - 1), ARGV[i])
            end
            head = head + #ARGV - 1
            redis.call('SET', KEYS[1], tostring(head))
            return {1, head}
            """, List.class);

    /** Replies {1, head, entry} once hidden, {3, head, entry} if it already was, {2, head} if missing, {0, head} on a moved head. */
    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> HIDE = RedisScript.of("""
            local head = tonumber(redis.call('GET', KEYS[1]) or '0')
            if head ~= tonumber(ARGV[1]) then
                return {0, head}
            end
            local entry = redis.call('HGET', KEYS[2], ARGV[2])
            if not entry then
                return {2, head}
            end
            if redis.call('SADD', KEYS[3], ARGV[2]) == 0 then
                return {3, head, entry}
            end
            redis.call('SET', KEYS[1], tostring(head + 1))
            return {1, head + 1, entry}
            """, List.class);

    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> HISTORY = RedisScript.of("""
            return {redis.call('HVALS', KEYS[1]), redis.call('SMEMBERS', KEYS[2])}
            """, List.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    private final Clock clock;

    public RedisMemoryStore(StringRedisTemplate redis, String keyPrefix, Clock clock) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public long head(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            String head = this.redis.opsForValue().get(key(work, "head"));
            return head == null ? 0 : Long.parseLong(head);
        }
        catch (DataAccessException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(producer, "producer");
        List<NewEntry> additions = List.copyOf(Objects.requireNonNull(entries, "entries"));
        if (additions.isEmpty()) {
            throw new IllegalArgumentException("An append needs at least one entry");
        }
        if (expectedHead < 0) {
            throw new MemoryConflictException(work, expectedHead, head(work), producer);
        }
        Instant now = this.clock.instant();
        List<MemoryEntry> appended = new ArrayList<>(additions.size());
        List<String> args = new ArrayList<>(additions.size() + 1);
        args.add(Long.toString(expectedHead));
        long next = expectedHead;
        for (NewEntry addition : additions) {
            MemoryEntry entry = new MemoryEntry(work, ++next, addition.slice(), addition.type(), addition.payload(),
                    producer, now, false);
            appended.add(entry);
            args.add(RedisDocuments.write(MemoryDocuments.entry(entry)));
        }
        List<?> reply = run(APPEND, work, List.of(key(work, "head"), key(work, "entries")), args);
        if (RedisDocuments.number(reply, 0) == 0) {
            throw new MemoryConflictException(work, expectedHead, RedisDocuments.number(reply, 1), producer);
        }
        return List.copyOf(appended);
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        Objects.requireNonNull(work, "work");
        List<?> reply = run(HIDE, work, List.of(key(work, "head"), key(work, "entries"), key(work, "hidden")),
                List.of(Long.toString(expectedHead), Long.toString(sequence)));
        long outcome = RedisDocuments.number(reply, 0);
        if (outcome == 0) {
            throw new MemoryConflictException(work, expectedHead, RedisDocuments.number(reply, 1));
        }
        if (outcome == 2) {
            throw new IllegalArgumentException("Work '%s' has no entry %d".formatted(work, sequence));
        }
        return entry((String) reply.get(2)).asHidden();
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        Objects.requireNonNull(work, "work");
        List<?> reply;
        try {
            reply = this.redis.execute(HISTORY, List.of(key(work, "entries"), key(work, "hidden")));
        }
        catch (DataAccessException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
        Set<String> hidden = Set.copyOf(RedisDocuments.texts(reply.get(1)));
        return RedisDocuments.texts(reply.get(0)).stream()
                .map(RedisMemoryStore::entry)
                .map(entry -> hidden.contains(Long.toString(entry.sequence())) ? entry.asHidden() : entry)
                .sorted(Comparator.comparingLong(MemoryEntry::sequence))
                .toList();
    }

    private List<?> run(RedisScript<List> script, WorkId work, List<String> keys, List<String> args) {
        try {
            return this.redis.execute(script, keys, args.toArray());
        }
        catch (DataAccessException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    private String key(WorkId work, String part) {
        return this.keys.tagged("board", work.value(), part);
    }

    private static MemoryEntry entry(String json) {
        return MemoryDocuments.entry(RedisDocuments.read(json));
    }

    private static IllegalStateException failed(String template, WorkId work, RuntimeException ex) {
        return new IllegalStateException(template.formatted(work), ex);
    }
}
