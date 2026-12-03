package com.davidparry.factory.adapter.azure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

/**
 * Cosmos DB contexts: one document per context, whose id is the context's, holding its version and
 * its objects. A factory context is saved only while the stored version is still the one it was
 * read at; any other context is saved over whatever is stored.
 */
public final class CosmosContexts implements ContextRepository {

    static final int TRIES = 8;

    private static final String VERSION = "version";

    private static final String OBJECTS = "objects";

    private final CosmosMemoryContainers containers;

    private final ContextCodec codec;

    public CosmosContexts(CosmosMemoryContainers containers, ContextCodec codec) {
        this.containers = Objects.requireNonNull(containers, "containers");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Context create() {
        return createWithId(UUID.randomUUID().toString());
    }

    @Override
    public Context createWithId(String id) {
        Objects.requireNonNull(id, "id");
        FactoryContext created = FactoryContext.empty(id).saved();
        if (!this.containers.create(this.containers.contexts(), document(created), what(id))) {
            throw new ContextConflictException(id, 0);
        }
        return created;
    }

    @Override
    public Context save(Context context) {
        Objects.requireNonNull(context, "context");
        if (!(context instanceof FactoryContext factory)) {
            return overwrite(context);
        }
        FactoryContext saved = factory.saved();
        boolean written;
        if (factory.version() == 0) {
            written = this.containers.create(this.containers.contexts(), document(saved), what(saved.getId()));
        }
        else {
            CosmosMemoryContainers.Stored stored = this.containers.read(this.containers.contexts(), factory.getId());
            written = stored != null && stored.number(VERSION) == factory.version()
                    && this.containers.replace(this.containers.contexts(), document(saved), stored.etag(),
                            what(saved.getId()));
        }
        if (!written) {
            throw new ContextConflictException(factory.getId(), factory.version());
        }
        return saved;
    }

    @Override
    public Context findById(String id) {
        Objects.requireNonNull(id, "id");
        CosmosMemoryContainers.Stored stored = this.containers.read(this.containers.contexts(), id);
        if (stored == null) {
            return null;
        }
        @SuppressWarnings("unchecked")
        List<Map<String, ?>> objects = (List<Map<String, ?>>) stored.document().getOrDefault(OBJECTS, List.of());
        return this.codec.context(id, stored.number(VERSION), objects);
    }

    @Override
    public void delete(Context context) {
        Objects.requireNonNull(context, "context");
        this.containers.delete(this.containers.contexts(), context.getId());
    }

    private Context overwrite(Context context) {
        long seen = 0;
        for (int tries = 0; tries < TRIES; tries++) {
            CosmosMemoryContainers.Stored stored = this.containers.read(this.containers.contexts(), context.getId());
            seen = stored == null ? 0 : stored.number(VERSION);
            FactoryContext saved = new FactoryContext(context.getId(), seen + 1, context.getObjects());
            boolean written = stored == null
                    ? this.containers.create(this.containers.contexts(), document(saved), what(saved.getId()))
                    : this.containers.replace(this.containers.contexts(), document(saved), stored.etag(),
                            what(saved.getId()));
            if (written) {
                return saved;
            }
        }
        throw new ContextConflictException(context.getId(), seen);
    }

    private Map<String, Object> document(FactoryContext context) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("id", context.getId());
        document.put(VERSION, context.version());
        document.put(OBJECTS, this.codec.objects(context));
        return document;
    }

    private static String what(String id) {
        return "Memory context " + id;
    }
}
