package com.davidparry.factory.adapter.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.embabel.agent.core.Blackboard;
import com.embabel.agent.core.Context;

/**
 * An Embabel context the factory's backends store: its objects, oldest first, and the version it was
 * read at. A backend saves it only while the stored version is still that one, so two writers
 * cannot both add to a context and lose one's objects.
 */
public final class FactoryContext implements Context {

    private final String id;

    private final long version;

    private final List<Object> objects;

    public FactoryContext(String id, long version, List<?> objects) {
        this.id = Objects.requireNonNull(id, "id");
        if (version < 0) {
            throw new IllegalArgumentException("A context's version starts at 0, not " + version);
        }
        this.version = version;
        this.objects = new ArrayList<>(objects == null ? List.of() : objects);
    }

    /** A context that has not been saved yet. */
    public static FactoryContext empty(String id) {
        return new FactoryContext(id, 0, List.of());
    }

    /** {@code context} as one the factory stores, read at {@code version} when it is not one already. */
    public static FactoryContext of(Context context, long version) {
        return context instanceof FactoryContext factory ? factory
                : new FactoryContext(context.getId(), version, context.getObjects());
    }

    @Override
    public String getId() {
        return this.id;
    }

    /** The version the context was read at; 0 before its first save. */
    public long version() {
        return this.version;
    }

    /** This context as saved, at the next version. */
    public FactoryContext saved() {
        return new FactoryContext(this.id, this.version + 1, getObjects());
    }

    @Override
    public void bind(String key, Object value) {
        addObject(value);
    }

    @Override
    public synchronized void addObject(Object value) {
        this.objects.add(Objects.requireNonNull(value, "value"));
    }

    @Override
    public synchronized List<Object> getObjects() {
        return List.copyOf(this.objects);
    }

    @Override
    public void populate(Blackboard blackboard) {
        getObjects().forEach(blackboard::addObject);
    }

    @Override
    public String infoString(Boolean verbose, int indent) {
        return "FactoryContext(id=%s, version=%d, objects=%d)".formatted(this.id, this.version, getObjects().size());
    }

    @Override
    public String toString() {
        return infoString(false, 0);
    }
}
