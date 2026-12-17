package com.davidparry.factory.domain.memory;

import java.util.List;

/**
 * Hears every append and hide the board accepts, and every one it refuses because the board moved,
 * after the store has answered. A listener cannot veto a change, and one that throws neither undoes
 * it nor stops the other listeners hearing it.
 *
 * <p>Listeners are for metrics and events. Nothing that memory must keep depends on one hearing a
 * change, because a listener that throws, or a process that stops after the store answered, loses
 * it; a run's end is learned from through the memory job written with it.
 */
public interface MemoryListener {

    /** Hears the entries of one accepted append, as they were stored. */
    default void onAppended(List<MemoryEntry> entries) {
    }

    /** Hears the entry of an accepted hide, marked hidden, even when it was hidden already. */
    default void onHidden(MemoryEntry entry) {
    }

    /** Hears an append or hide the store refused because the board had moved. */
    default void onConflict(MemoryConflictException conflict) {
    }
}
