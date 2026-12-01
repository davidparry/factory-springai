package com.davidparry.factory.domain.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Memory that outlives one work's board, after Embabel's {@code Context}: named bindings plus an
 * ordered list of entries, kept by a {@link ContextRepository} under a {@link ContextId}. A run
 * copies a context's entries onto its board when it first starts, and adds what it learned when
 * it completes.
 *
 * <p>Not thread-safe. Repositories hand out copies, so an edit only counts once it is saved.
 */
public final class MemoryContext {

    private final ContextId id;

    private final List<ContextEntry> entries = new ArrayList<>();

    private final Map<String, ContextEntry> bindings = new LinkedHashMap<>();

    public MemoryContext(ContextId id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public ContextId id() {
        return this.id;
    }

    /** Names an entry; binding the name again replaces what it named. */
    public MemoryContext bind(String name, ContextEntry entry) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A binding needs a name");
        }
        this.bindings.put(name.trim(), Objects.requireNonNull(entry, "entry"));
        return this;
    }

    public Optional<ContextEntry> get(String name) {
        return Optional.ofNullable(this.bindings.get(name));
    }

    /**
     * Adds an entry at the end, unless the context already holds one with the same content, so
     * promoting the same run twice adds nothing.
     *
     * @return whether the entry was added
     */
    public boolean add(ContextEntry entry) {
        Objects.requireNonNull(entry, "entry");
        if (this.entries.stream().anyMatch(held -> held.sameContentAs(entry))) {
            return false;
        }
        this.entries.add(entry);
        return true;
    }

    /** The newest entry of the slice. */
    public Optional<ContextEntry> last(MemoryId slice) {
        List<ContextEntry> matching = entries(slice);
        return matching.isEmpty() ? Optional.empty() : Optional.of(matching.getLast());
    }

    /** Every entry the context holds, oldest first. */
    public List<ContextEntry> entries() {
        return Collections.unmodifiableList(this.entries);
    }

    public List<ContextEntry> entries(MemoryId slice) {
        return this.entries.stream().filter(entry -> entry.slice().equals(slice)).toList();
    }

    public Map<String, ContextEntry> bindings() {
        return Collections.unmodifiableMap(this.bindings);
    }

    public MemoryContext copy() {
        MemoryContext copy = new MemoryContext(this.id);
        copy.entries.addAll(this.entries);
        copy.bindings.putAll(this.bindings);
        return copy;
    }

    /**
     * A copy that keeps this context's bindings and holds {@code entries} in the order given, and
     * nothing else. An empty list clears the entries and leaves the id.
     */
    public MemoryContext replaceEntries(List<ContextEntry> entries) {
        Objects.requireNonNull(entries, "entries");
        MemoryContext copy = new MemoryContext(this.id);
        copy.bindings.putAll(this.bindings);
        for (ContextEntry entry : entries) {
            copy.entries.add(Objects.requireNonNull(entry, "entry"));
        }
        return copy;
    }

    @Override
    public String toString() {
        return "MemoryContext[id=%s, entries=%d, bindings=%s]".formatted(this.id, this.entries.size(),
                this.bindings.keySet());
    }
}
