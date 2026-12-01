package com.davidparry.factory.adapter.redis;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Redis propositions: each id is a GUID and a shared index maps each id to its context.
 * Each context keeps, under its hash tag, a hash of its propositions, their subjects, the active
 * one per subject and when each was last accessed. A save checks and moves the active marker in
 * the same script that writes the proposition, so a context never holds two active propositions
 * about one subject. Only the context is narrowed in Redis; the rest of a query stays in
 * {@link PropositionQuery#select}.
 */
public final class RedisPropositionRepository implements PropositionRepository {

    /**
     * KEYS: propositions, subjects, active, accessed. ARGV: id, proposition, subject, '1' if
     * active, last access, 'existing' for an update. Replies 1 once written, 0 when another
     * proposition is active on the subject, -1 when an update finds nothing stored.
     */
    private static final RedisScript<Long> SAVE = RedisScript.of("""
            local stored = redis.call('HGET', KEYS[2], ARGV[1])
            if ARGV[6] == 'existing' and not stored then
                return -1
            end
            local holder = redis.call('HGET', KEYS[3], ARGV[3])
            if ARGV[4] == '1' and holder and holder ~= ARGV[1] then
                return 0
            end
            if stored and redis.call('HGET', KEYS[3], stored) == ARGV[1] then
                redis.call('HDEL', KEYS[3], stored)
            end
            redis.call('HSET', KEYS[1], ARGV[1], ARGV[2])
            redis.call('HSET', KEYS[2], ARGV[1], ARGV[3])
            redis.call('HSET', KEYS[4], ARGV[1], ARGV[5])
            if ARGV[4] == '1' then
                redis.call('HSET', KEYS[3], ARGV[3], ARGV[1])
            end
            return 1
            """, Long.class);

    /** KEYS: propositions, accessed. ARGV: the access time, then the ids; unknown ids are skipped. */
    private static final RedisScript<Long> TOUCH = RedisScript.of("""
            for i = 2, #ARGV do
                if redis.call('HEXISTS', KEYS[1], ARGV[i]) == 1 then
                    redis.call('HSET', KEYS[2], ARGV[i], ARGV[1])
                end
            end
            return 1
            """, Long.class);

    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> ONE = RedisScript.of("""
            return {redis.call('HGET', KEYS[1], ARGV[1]), redis.call('HGET', KEYS[2], ARGV[1])}
            """, List.class);

    @SuppressWarnings("rawtypes")
    private static final RedisScript<List> ALL = RedisScript.of("""
            return {redis.call('HVALS', KEYS[1]), redis.call('HGETALL', KEYS[2])}
            """, List.class);

    private final StringRedisTemplate redis;

    private final RedisKeys keys;

    public RedisPropositionRepository(StringRedisTemplate redis, String keyPrefix) {
        this.redis = Objects.requireNonNull(redis, "redis");
        this.keys = new RedisKeys(keyPrefix);
    }

    @Override
    public Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        try {
            return proposition.id() == null ? insert(proposition) : update(proposition);
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(
                    "Proposition in context '%s' could not be written".formatted(proposition.context()), ex);
        }
    }

    @Override
    public Optional<Proposition> findById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            String context = this.redis.<String, String>opsForHash().get(index(), id.toString());
            if (context == null) {
                return Optional.empty();
            }
            ContextId owner = new ContextId(context);
            List<?> reply = this.redis.execute(ONE, List.of(key(owner, "propositions"), key(owner, "accessed")),
                    id.toString());
            if (reply == null || reply.isEmpty() || reply.get(0) == null) {
                return Optional.empty();
            }
            return Optional.of(read((String) reply.get(0), (String) reply.get(1)));
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException("Proposition %s could not be read".formatted(id), ex);
        }
    }

    @Override
    public List<Proposition> query(PropositionQuery query, Instant now) {
        Objects.requireNonNull(query, "query");
        return query.select(all(query.contextId()), now);
    }

    @Override
    public List<Proposition> findBySubject(ContextId context, String subject) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(subject, "subject");
        return all(context).stream()
                .filter(proposition -> proposition.subject().equals(subject))
                .sorted(Comparator.comparing(Proposition::created))
                .toList();
    }

    @Override
    public void touchAccessed(Collection<UUID> ids, Instant now) {
        Objects.requireNonNull(ids, "ids");
        Objects.requireNonNull(now, "now");
        List<String> wanted = ids.stream().filter(Objects::nonNull).distinct().map(UUID::toString).toList();
        if (wanted.isEmpty()) {
            return;
        }
        try {
            List<String> contexts = this.redis.<String, String>opsForHash().multiGet(index(), wanted);
            Map<String, List<String>> byContext = new LinkedHashMap<>();
            for (int i = 0; i < wanted.size(); i++) {
                if (contexts.get(i) != null) {
                    byContext.computeIfAbsent(contexts.get(i), context -> new ArrayList<>()).add(wanted.get(i));
                }
            }
            byContext.forEach((context, touched) -> {
                ContextId owner = new ContextId(context);
                List<String> args = new ArrayList<>(touched.size() + 1);
                args.add(now.toString());
                args.addAll(touched);
                this.redis.execute(TOUCH, List.of(key(owner, "propositions"), key(owner, "accessed")), args.toArray());
            });
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException("Proposition access times could not be written", ex);
        }
    }

    private Proposition insert(Proposition proposition) {
        Proposition saved = proposition.withId(UUID.randomUUID());
        String id = saved.id().toString();
        this.redis.opsForHash().put(index(), id, saved.context().value());
        if (write(saved, "new") != 1) {
            this.redis.opsForHash().delete(index(), id);
            throw activeTaken(saved);
        }
        return saved;
    }

    private Proposition update(Proposition proposition) {
        Object stored = this.redis.opsForHash().get(index(), proposition.id().toString());
        if (stored == null) {
            throw new IllegalStateException("Proposition %s is not stored".formatted(proposition.id()));
        }
        if (!proposition.context().value().equals(stored)) {
            throw new IllegalStateException("Proposition %s belongs to context '%s'; it cannot move to '%s'"
                    .formatted(proposition.id(), stored, proposition.context()));
        }
        long outcome = write(proposition, "existing");
        if (outcome == -1) {
            throw new IllegalStateException("Proposition %s is not stored".formatted(proposition.id()));
        }
        if (outcome != 1) {
            throw activeTaken(proposition);
        }
        return proposition;
    }

    private long write(Proposition proposition, String mode) {
        ContextId context = proposition.context();
        Long outcome = this.redis.execute(SAVE,
                List.of(key(context, "propositions"), key(context, "subjects"), key(context, "active"),
                        key(context, "accessed")),
                proposition.id().toString(), RedisDocuments.write(MemoryDocuments.proposition(proposition)),
                proposition.subject(), proposition.status() == PropositionStatus.ACTIVE ? "1" : "0",
                proposition.lastAccessed().toString(), mode);
        return outcome == null ? 0 : outcome;
    }

    private List<Proposition> all(ContextId context) {
        List<?> reply;
        try {
            reply = this.redis.execute(ALL, List.of(key(context, "propositions"), key(context, "accessed")));
        }
        catch (DataAccessException ex) {
            throw new IllegalStateException("Propositions in context '%s' could not be read".formatted(context), ex);
        }
        List<String> times = RedisDocuments.texts(reply.get(1));
        Map<String, String> accessed = new HashMap<>();
        for (int i = 0; i + 1 < times.size(); i += 2) {
            accessed.put(times.get(i), times.get(i + 1));
        }
        List<Proposition> propositions = new ArrayList<>();
        for (String json : RedisDocuments.texts(reply.get(0))) {
            Map<String, Object> fields = RedisDocuments.read(json);
            String lastAccessed = accessed.get(String.valueOf(fields.get("id")));
            if (lastAccessed != null) {
                fields.put("lastAccessed", lastAccessed);
            }
            propositions.add(MemoryDocuments.proposition(fields));
        }
        return propositions;
    }

    private static Proposition read(String json, String lastAccessed) {
        Map<String, Object> fields = RedisDocuments.read(json);
        if (lastAccessed != null) {
            fields.put("lastAccessed", lastAccessed);
        }
        return MemoryDocuments.proposition(fields);
    }

    private static IllegalStateException activeTaken(Proposition proposition) {
        return new IllegalStateException("Context '%s' already holds an active proposition on that subject"
                .formatted(proposition.context()));
    }

    private String index() {
        return this.keys.shared("propositions", "contexts");
    }

    private String key(ContextId context, String part) {
        return this.keys.tagged("propositions", context.value(), part);
    }
}
