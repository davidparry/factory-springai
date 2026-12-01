package com.davidparry.factory.domain.agent;

/**
 * Tokens one run may spend across all of its steps, and how many it has spent already.
 */
public record RunBudget(long maxTokens, long spentTokens) {

    public RunBudget {
        if (maxTokens < 1 || spentTokens < 0) {
            throw new IllegalArgumentException(
                    "A run budget needs a positive limit and no negative spend, not %d of %d".formatted(spentTokens,
                            maxTokens));
        }
    }

    public static RunBudget unlimited() {
        return new RunBudget(Long.MAX_VALUE, 0);
    }

    public static RunBudget of(long maxTokens) {
        return new RunBudget(maxTokens, 0);
    }

    public boolean limited() {
        return this.maxTokens != Long.MAX_VALUE;
    }

    public long remaining() {
        return Math.max(0, this.maxTokens - this.spentTokens);
    }

    /** Whether spending {@code tokens} more stays within the limit. */
    public boolean allows(long tokens) {
        return tokens <= remaining();
    }

    /**
     * This budget with {@code tokens} more spent, capped at the limit; negative spend counts as none,
     * and an unlimited budget is returned as it is.
     */
    public RunBudget spend(long tokens) {
        if (!limited()) {
            return this;
        }
        return new RunBudget(this.maxTokens, Math.min(this.maxTokens, this.spentTokens + Math.max(0, tokens)));
    }
}
