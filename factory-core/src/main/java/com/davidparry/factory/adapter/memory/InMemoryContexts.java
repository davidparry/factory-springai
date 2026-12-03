package com.davidparry.factory.adapter.memory;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

/**
 * Contexts in this JVM's memory, for local runs and tests. Unlike Embabel's in-memory repository it
 * drops nothing, because a run's memory contexts and every link's index live here; and like every
 * factory backend it saves a context only at the version it was read at.
 */
public final class InMemoryContexts implements ContextRepository {

    private final Map<String, FactoryContext> stored = new ConcurrentHashMap<>();

    @Override
    public Context create() {
        return createWithId(UUID.randomUUID().toString());
    }

    @Override
    public Context createWithId(String id) {
        Objects.requireNonNull(id, "id");
        FactoryContext created = FactoryContext.empty(id).saved();
        if (this.stored.putIfAbsent(id, created) != null) {
            throw new ContextConflictException(id, 0);
        }
        return created;
    }

    @Override
    public Context save(Context context) {
        FactoryContext saving = FactoryContext.of(context, 0);
        return this.stored.compute(saving.getId(), (id, current) -> {
            long at = current == null ? 0 : current.version();
            if (context instanceof FactoryContext && saving.version() != at) {
                throw new ContextConflictException(id, saving.version());
            }
            return new FactoryContext(id, at, saving.getObjects()).saved();
        });
    }

    @Override
    public Context findById(String id) {
        FactoryContext found = this.stored.get(id);
        return found == null ? null : new FactoryContext(id, found.version(), found.getObjects());
    }

    @Override
    public void delete(Context context) {
        this.stored.remove(context.getId());
    }
}
