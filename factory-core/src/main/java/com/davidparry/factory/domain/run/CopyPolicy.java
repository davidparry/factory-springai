package com.davidparry.factory.domain.run;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.davidparry.factory.domain.memory.ContextEntry;

/**
 * Which of a context's entries a run copies onto its board at its first start, given the entries of
 * the contexts it reads before that one. {@link #everyEntry()} is the default: each context is
 * copied whole, as runs always have, so an entry two contexts hold reaches the board twice. With
 * {@code factory.memory.v2.retire.context-copies}, {@link #once()} copies each entry once, from
 * the first context that holds it.
 */
@FunctionalInterface
public interface CopyPolicy {

    /** The entries of {@code entries} to copy, after contexts that hold {@code earlier}. */
    List<ContextEntry> copies(List<ContextEntry> entries, List<ContextEntry> earlier);

    /** Every entry the context holds. */
    static CopyPolicy everyEntry() {
        return (entries, earlier) -> List.copyOf(entries);
    }

    /**
     * Every entry no earlier context holds, and none twice: an entry is held already when one has
     * the same slice, type and payload, or came from the same board entry, whatever was made of it.
     */
    static CopyPolicy once() {
        return (entries, earlier) -> {
            List<ContextEntry> copies = new ArrayList<>();
            for (ContextEntry entry : entries) {
                if (Stream.concat(earlier.stream(), copies.stream()).noneMatch(held -> same(held, entry))) {
                    copies.add(entry);
                }
            }
            return List.copyOf(copies);
        };
    }

    private static boolean same(ContextEntry held, ContextEntry entry) {
        return held.sameContentAs(entry) || held.origin() != null && held.origin().equals(entry.origin());
    }
}
