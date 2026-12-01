package com.davidparry.factory.adapter.memory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

/**
 * Contexts in this JVM's memory. Once more than {@code windowSize} are held, the one used least
 * recently is dropped, so a long-lived process cannot grow without bound; that memory is lost.
 */
public final class InMemoryContextRepository implements ContextRepository {

    public static final int DEFAULT_WINDOW_SIZE = 1000;

    private final Map<ContextId, MemoryContext> contexts;

    public InMemoryContextRepository() {
        this(DEFAULT_WINDOW_SIZE);
    }

    public InMemoryContextRepository(int windowSize) {
        if (windowSize < 1) {
            throw new IllegalArgumentException("The context window must hold at least one context");
        }
        this.contexts = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<ContextId, MemoryContext> eldest) {
                return size() > windowSize;
            }
        };
    }

    @Override
    public MemoryContext create() {
        return createWithId(new ContextId(UUID.randomUUID().toString()));
    }

    @Override
    public synchronized MemoryContext createWithId(ContextId id) {
        Objects.requireNonNull(id, "id");
        if (this.contexts.containsKey(id)) {
            throw new IllegalStateException("A memory context with id " + id + " already exists");
        }
        MemoryContext context = new MemoryContext(id);
        this.contexts.put(id, context.copy());
        return context;
    }

    @Override
    public synchronized MemoryContext save(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        this.contexts.put(context.id(), context.copy());
        return context;
    }

    @Override
    public synchronized int addEntries(ContextId id, List<ContextEntry> entries) {
        Objects.requireNonNull(id, "id");
        List<ContextEntry> adding = List.copyOf(entries);
        MemoryContext context = this.contexts.computeIfAbsent(id, MemoryContext::new);
        int added = 0;
        for (ContextEntry entry : adding) {
            if (context.add(entry)) {
                added++;
            }
        }
        return added;
    }

    @Override
    public synchronized Optional<MemoryContext> findById(ContextId id) {
        MemoryContext stored = this.contexts.get(Objects.requireNonNull(id, "id"));
        return stored == null ? Optional.empty() : Optional.of(stored.copy());
    }

    @Override
    public synchronized void delete(MemoryContext context) {
        this.contexts.remove(Objects.requireNonNull(context, "context").id());
    }
}
