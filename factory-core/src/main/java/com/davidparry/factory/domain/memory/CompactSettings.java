package com.davidparry.factory.domain.memory;

import java.util.List;
import java.util.Objects;

/**
 * When a board slice is compacted: hide oldest visible entries once they exceed {@code afterTokens},
 * keep the newest that still fit in {@code keepTokens}, and append a summary of what was hidden.
 *
 * <p>{@code factory.memory.compact} sets these; what it leaves out comes from {@link #defaults()}.
     * {@link MemoryId#CHECKPOINTS} is refused: a summary in place of a checkpoint would leave the run
     * nowhere to resume from. {@link MemoryId#SESSIONS} is refused: a summary in place of the session
     * directory would drop the ids a client uses to find its conversation.
 *
 * @param slices slices that may be compacted; empty disables compaction
 */
public record CompactSettings(List<MemoryId> slices, int afterTokens, int keepTokens) {

    public CompactSettings {
        slices = slices == null ? List.of() : List.copyOf(slices);
        for (MemoryId slice : slices) {
            Objects.requireNonNull(slice, "slice");
            if (slice.equals(MemoryId.CHECKPOINTS) || slice.equals(MemoryId.SESSIONS)) {
                throw new IllegalArgumentException("The " + slice + " slice cannot be compacted");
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

    /** Compacts prior-qa once it passes 2000 tokens, keeping the newest entries that fit in 800. */
    public static CompactSettings defaults() {
        return new CompactSettings(List.of(MemoryId.PRIOR_QA), 2000, 800);
    }
}
