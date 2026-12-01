package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Optional;

/**
 * Keeps {@link MemoryContext}s, after Embabel's {@code ContextRepository}: a run copies a context's
 * entries onto its board when it first starts and adds what it learned when it completes. Contexts
 * go in and come out as copies, so changing one changes nothing stored until it is saved.
 *
 * <p>An adapter may keep a bounded window of contexts and drop the one used least recently past
 * it, which then reads as never stored. The in-memory adapter does; the others keep every context
 * until it is deleted.
 */
public interface ContextRepository {

    /** Stores a new, empty context under a fresh id and returns it. */
    MemoryContext create();

    /**
     * Stores a new, empty context under {@code id} and returns it. An id that is taken is refused
     * with {@code IllegalStateException}, so no memory is replaced.
     */
    MemoryContext createWithId(ContextId id);

    /**
     * Stores {@code context}'s entries and bindings under its id, replacing what was stored there,
     * and returns {@code context}.
     */
    MemoryContext save(MemoryContext context);

    /**
     * Adds, in order, the entries the context does not already hold with the same content, and
     * stores the context first if it is not stored. Each call is atomic, so concurrent calls on one
     * context keep every entry, and repeating a call adds nothing.
     *
     * @return how many entries were added
     */
    int addEntries(ContextId id, List<ContextEntry> entries);

    /** A copy of the context stored under {@code id}, or empty when none is. */
    Optional<MemoryContext> findById(ContextId id);

    /**
     * Removes the context stored under {@code context}'s id. Deleting a context that is not stored
     * does nothing.
     */
    void delete(MemoryContext context);
}
