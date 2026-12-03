package com.davidparry.factory.adapter.memory;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;

/**
 * Changes one context and saves it, reading it again when another writer saved it first, so every
 * writer's objects end up in it.
 */
public final class ContextUpdates {

    static final int TRIES = 8;

    private ContextUpdates() {
    }

    /**
     * Applies {@code change} to context {@code id}, an empty one when it does not exist yet, and saves
     * it when {@code change} says it changed anything.
     */
    public static void update(ContextRepository contexts, String id, Predicate<Context> change) {
        Objects.requireNonNull(change, "change");
        ContextConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            Context found = contexts.findById(id);
            Context context = found != null ? found : FactoryContext.empty(id);
            if (!change.test(context)) {
                return;
            }
            try {
                contexts.save(context);
                return;
            }
            catch (ContextConflictException moved) {
                last = moved;
            }
        }
        throw last;
    }

    /**
     * Replaces every object of context {@code id} with {@code objects}, in their order, and returns
     * the context as saved, or {@code null} when there is no context {@code id}. A writer that saved
     * it in between is read again and replaced as well.
     */
    public static @Nullable Context replace(ContextRepository contexts, String id, List<?> objects) {
        Objects.requireNonNull(objects, "objects");
        ContextConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            Context found = contexts.findById(id);
            if (found == null) {
                return null;
            }
            try {
                return contexts.save(new FactoryContext(id, FactoryContext.of(found, 0).version(), objects));
            }
            catch (ContextConflictException moved) {
                last = moved;
            }
        }
        throw last;
    }
}
