package com.davidparry.factory.adapter.memory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryListener;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Wraps a {@link MemoryStore} and tells listeners about every append and hide it accepts and every
 * one it refuses with a {@link MemoryConflictException}. Listeners run on the writer's thread after
 * the store has answered; one that throws is logged and skipped, so observing the board can never
 * fail a write or hide it from the other listeners.
 */
public class ObservedMemoryStore implements MemoryStore {

    private static final Logger log = LoggerFactory.getLogger(ObservedMemoryStore.class);

    private final MemoryStore delegate;

    private final List<MemoryListener> listeners;

    public ObservedMemoryStore(MemoryStore delegate, List<MemoryListener> listeners) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.listeners = List.copyOf(Objects.requireNonNull(listeners, "listeners"));
    }

    @Override
    public long head(WorkId work) {
        return this.delegate.head(work);
    }

    @Override
    public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
        List<MemoryEntry> appended;
        try {
            appended = this.delegate.append(work, expectedHead, producer, entries);
        }
        catch (MemoryConflictException ex) {
            tell(listener -> listener.onConflict(ex));
            throw ex;
        }
        tell(listener -> listener.onAppended(appended));
        return appended;
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        MemoryEntry hidden;
        try {
            hidden = this.delegate.hide(work, expectedHead, sequence);
        }
        catch (MemoryConflictException ex) {
            tell(listener -> listener.onConflict(ex));
            throw ex;
        }
        tell(listener -> listener.onHidden(hidden));
        return hidden;
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        return this.delegate.history(work);
    }

    @Override
    public List<MemoryEntry> visible(WorkId work, MemoryId slice) {
        return this.delegate.visible(work, slice);
    }

    @Override
    public Optional<MemoryEntry> latest(WorkId work, MemoryId slice) {
        return this.delegate.latest(work, slice);
    }

    private void tell(Consumer<MemoryListener> event) {
        for (MemoryListener listener : this.listeners) {
            try {
                event.accept(listener);
            }
            catch (RuntimeException ex) {
                log.warn("Memory listener {} failed and was skipped", listener.getClass().getName(), ex);
            }
        }
    }
}
