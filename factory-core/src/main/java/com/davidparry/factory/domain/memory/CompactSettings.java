package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.davidparry.factory.domain.memory.ProtectedSlices.Category;

/**
 * Which board slices are compacted and when: once a slice's visible entries exceed
 * {@code afterTokens}, with {@code keepTokens} bounding what stands in for the entries left out.
 *
 * <p>{@code factory.memory.compact} sets these; what it leaves out comes from {@link #defaults()}.
 * Only an advisory slice, by {@link ProtectedSlices}, is taken: a summary in place of a run's
 * attempts or checkpoints would leave it nowhere to resume from, one in place of the session
 * directory would drop the ids a client finds its conversation by, and one in place of
 * requirements would cut what a step's answer must rest on.
 *
 * @param slices slices that may be compacted; empty disables compaction
 */
public record CompactSettings(List<MemoryId> slices, int afterTokens, int keepTokens) {

    public CompactSettings {
        slices = slices == null ? List.of() : List.copyOf(slices);
        for (MemoryId slice : slices) {
            Objects.requireNonNull(slice, "slice");
            Category category = ProtectedSlices.categoryOf(slice);
            if (category != Category.ADVISORY) {
                throw new IllegalArgumentException("The %s slice cannot be compacted: it holds %s, and only advisory"
                        .formatted(slice, category.name().replace('_', ' ').toLowerCase(Locale.ROOT))
                        + " slices can be");
            }
        }
        if (afterTokens < 1 || keepTokens < 1 || keepTokens > afterTokens) {
            throw new IllegalArgumentException(
                    "Compaction needs 1 <= keep-tokens <= after-tokens, not after=%d keep=%d".formatted(afterTokens,
                            keepTokens));
        }
    }

    /** Compacts no slice. */
    public static CompactSettings disabled() {
        return new CompactSettings(List.of(), 1, 1);
    }

    /** Compacts prior-qa once it passes 2000 tokens, with 800 for what stands in for the entries left out. */
    public static CompactSettings defaults() {
        return new CompactSettings(List.of(MemoryId.PRIOR_QA), 2000, 800);
    }
}
