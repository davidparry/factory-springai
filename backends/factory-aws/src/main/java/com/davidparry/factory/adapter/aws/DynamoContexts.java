package com.davidparry.factory.adapter.aws;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextConflictException;
import com.davidparry.factory.adapter.memory.FactoryContext;

/**
 * DynamoDB contexts: each context is one versioned document, its objects as one JSON array in the
 * body. A factory context is saved only while the stored version is still the one it was read at;
 * any other context is saved over whatever is stored.
 */
public final class DynamoContexts implements ContextRepository {

    static final int TRIES = 8;

    private final DynamoMemoryTables tables;

    private final ContextCodec codec;

    public DynamoContexts(DynamoMemoryTables tables, ContextCodec codec) {
        this.tables = Objects.requireNonNull(tables, "tables");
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
        if (!write(created, null)) {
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
        if (!write(saved, factory.version() == 0 ? null : factory.version())) {
            throw new ContextConflictException(factory.getId(), factory.version());
        }
        return saved;
    }

    @Override
    public Context findById(String id) {
        Objects.requireNonNull(id, "id");
        DynamoMemoryTables.Versioned stored = this.tables.read(this.tables.contexts(), id);
        return stored == null ? null
                : this.codec.readObjects(id, stored.version(), new String(stored.body(), StandardCharsets.UTF_8));
    }

    @Override
    public void delete(Context context) {
        Objects.requireNonNull(context, "context");
        this.tables.delete(this.tables.contexts(), context.getId());
    }

    private Context overwrite(Context context) {
        long seen = 0;
        for (int tries = 0; tries < TRIES; tries++) {
            DynamoMemoryTables.Versioned stored = this.tables.read(this.tables.contexts(), context.getId());
            seen = stored == null ? 0 : stored.version();
            FactoryContext saved = new FactoryContext(context.getId(), seen + 1, context.getObjects());
            if (write(saved, stored == null ? null : seen)) {
                return saved;
            }
        }
        throw new ContextConflictException(context.getId(), seen);
    }

    private boolean write(FactoryContext context, Long expected) {
        return this.tables.write(this.tables.contexts(), context.getId(), expected,
                Map.of(DynamoMemoryTables.VERSION, AttributeValue.fromN(Long.toString(context.version()))),
                this.codec.writeObjects(context).getBytes(StandardCharsets.UTF_8), "Memory context " + context.getId());
    }
}
