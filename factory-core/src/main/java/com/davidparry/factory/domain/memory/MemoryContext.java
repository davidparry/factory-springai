package com.davidparry.factory.domain.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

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

    /**
     * A copy with {@code edits} made by {@code editor} at {@code nowMillis}, keeping the bindings.
     * Positions name this context's entries. A corrected entry keeps its place and is now the
     * editor's; additions follow the rest in the order given. An edit to an entry this context does
     * not hold, two edits to one entry, and an addition it already holds are refused.
     */
    public MemoryContext edited(List<ContextEdit> edits, Producer editor, long nowMillis) {
        String by = Objects.requireNonNull(editor, "editor").toString();
        Map<Integer, ContextEdit> targeted = new HashMap<>();
        List<ContextEntry> added = new ArrayList<>();
        for (ContextEdit edit : edits) {
            switch (edit) {
                case ContextEdit.Add add -> added.add(new ContextEntry(add.slice(), add.type(), add.payload(), by,
                        nowMillis));
                case ContextEdit.Correct correct -> target(targeted, correct.position(), correct);
                case ContextEdit.Revoke revoke -> target(targeted, revoke.position(), revoke);
            }
        }
        MemoryContext copy = new MemoryContext(this.id);
        copy.bindings.putAll(this.bindings);
        for (int position = 0; position < this.entries.size(); position++) {
            ContextEntry entry = this.entries.get(position);
            if (!targeted.containsKey(position)) {
                copy.entries.add(entry);
            } else if (targeted.get(position) instanceof ContextEdit.Correct correct) {
                copy.entries.add(new ContextEntry(entry.slice(), entry.type(), correct.payload(), by, nowMillis,
                        entry.origin()));
            }
        }
        for (ContextEntry entry : added) {
            if (!copy.add(entry)) {
                throw new IllegalArgumentException("Context %s already holds an entry that says that".formatted(this.id));
            }
        }
        return copy;
    }

    /**
     * A digest of the entries in order and of the bindings by name. Any write that changes what this
     * context holds changes it, so an edit made against one version can be refused once another write
     * has landed.
     */
    public String version() {
        StringBuilder canonical = new StringBuilder(field(Integer.toString(this.entries.size())));
        this.entries.forEach(entry -> canonical.append(canonical(entry)));
        new TreeMap<>(this.bindings).forEach((name, entry) -> canonical.append(field(name)).append(canonical(entry)));
        return TextDigest.sha256(canonical.toString());
    }

    @Override
    public String toString() {
        return "MemoryContext[id=%s, entries=%d, bindings=%s]".formatted(this.id, this.entries.size(),
                this.bindings.keySet());
    }

    private void target(Map<Integer, ContextEdit> targeted, int position, ContextEdit edit) {
        if (position >= this.entries.size()) {
            throw new IllegalArgumentException("Context %s holds no entry at position %d".formatted(this.id, position));
        }
        if (targeted.putIfAbsent(position, edit) != null) {
            throw new IllegalArgumentException("Two edits name the entry at position %d of context %s"
                    .formatted(position, this.id));
        }
    }

    private static String canonical(ContextEntry entry) {
        return field(entry.slice().value()) + field(entry.type()) + field(entry.payload()) + field(entry.producer())
                + field(Long.toString(entry.addedAtMillis()))
                + field(entry.origin() == null ? "" : entry.origin().toString());
    }

    private static String field(String value) {
        return value.length() + ":" + value;
    }
}
