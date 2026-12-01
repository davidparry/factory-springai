package com.davidparry.factory.domain.model;

/**
 * The prompt tokens of one or more model calls, split by how the provider bills them: read fresh,
 * read from its prompt cache, or written to that cache for the default lifetime or the longer one a
 * request can ask for. {@link #total()} is every token the model read, which is what windows,
 * budgets and calibration count.
 */
public record PromptUsage(long uncached, long cacheRead, long cacheWrite, long cacheWriteLong) {

    public static final PromptUsage NONE = new PromptUsage(0, 0, 0, 0);

    public PromptUsage {
        if (uncached < 0 || cacheRead < 0 || cacheWrite < 0 || cacheWriteLong < 0) {
            throw new IllegalArgumentException(
                    "Prompt usage has no negative parts, not uncached=%d cacheRead=%d cacheWrite=%d cacheWriteLong=%d"
                            .formatted(uncached, cacheRead, cacheWrite, cacheWriteLong));
        }
    }

    /** A prompt read without the cache, as every prompt is on a provider that reports none. */
    public static PromptUsage uncached(long tokens) {
        return new PromptUsage(tokens, 0, 0, 0);
    }

    public long total() {
        return this.uncached + this.cacheRead + this.cacheWrite + this.cacheWriteLong;
    }

    public PromptUsage plus(PromptUsage other) {
        return new PromptUsage(this.uncached + other.uncached, this.cacheRead + other.cacheRead,
                this.cacheWrite + other.cacheWrite, this.cacheWriteLong + other.cacheWriteLong);
    }
}
