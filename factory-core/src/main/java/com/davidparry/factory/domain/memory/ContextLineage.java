package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Where the entries a run copied from one memory context came from: one entry of the
 * {@link MemoryId#CONTEXT_LINEAGE} slice, appended directly after the copies in the same append. A
 * copy is written under the context's producer, so this keeps, for each copy in the order it was
 * appended, the producer and time it had in the context and the board entry it was first written as.
 * Values are plain strings and numbers, because board payloads stay free of domain types.
 *
 * @param context the context the copies came from
 */
public record ContextLineage(String context, List<Copy> copies) {

    public ContextLineage {
        if (context == null || context.isBlank()) {
            throw new IllegalArgumentException("A lineage names its context");
        }
        copies = copies == null ? List.of() : List.copyOf(copies);
    }

    /** The lineage of {@code entries}, copied from {@code context} in this order. */
    public static ContextLineage of(ContextId context, List<ContextEntry> entries) {
        return new ContextLineage(Objects.requireNonNull(context, "context").value(),
                entries.stream().map(Copy::of).toList());
    }

    /**
     * One copy's provenance.
     *
     * @param originWork the work of the board entry the context entry came from, or {@code null}
     *        when the context did not record one
     * @param originSequence that entry's sequence, or 0 when there is none
     */
    public record Copy(String producer, long addedAtMillis, String originWork, long originSequence) {

        static Copy of(ContextEntry entry) {
            EntryRef origin = entry.origin();
            return new Copy(entry.producer(), entry.addedAtMillis(), origin == null ? null : origin.work().value(),
                    origin == null ? 0 : origin.sequence());
        }

        /** The board entry the copy was first written as, when the context recorded one. */
        public Optional<EntryRef> origin() {
            return this.originWork == null ? Optional.empty()
                    : Optional.of(new EntryRef(new WorkId(this.originWork), this.originSequence));
        }
    }
}
