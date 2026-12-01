package com.davidparry.factory.domain.model;

/**
 * How one agent's calls may spend its model's window: what is usable, what the agent's system
 * prompt, skills, tool schemas and output format take on every call, and what is reserved for the
 * reply and tool results. What is left after the task input is what memory may use.
 *
 * <pre>
 * usable    = window * fill-ratio, or max-prompt-tokens       (ModelProfile#usable)
 * fixed     = system prompt + skills + tool schemas + output format, measured at composition
 * reserved  = max-tokens + tool calls * tool-result cap + safety margin
 * available = usable - fixed - reserved - task input          what memory may use
 * </pre>
 *
 * {@link #promptCeiling()} is what a single request may hold once the reply is reserved; tool
 * results that pile up during a call count against it too.
 */
public record ContextBudget(int usable, int fixed, int reserved) {

    public ContextBudget {
        if (usable < 1 || fixed < 0 || reserved < 0) {
            throw new IllegalArgumentException(
                    "A context budget needs a positive usable size and no negative parts, not usable=%d fixed=%d reserved=%d"
                            .formatted(usable, fixed, reserved));
        }
    }

    /** Fails when the agent cannot fit on the model before any memory or task is added. */
    public static ContextBudget plan(String agent, String model, int usable, int fixed, int reserved) {
        if ((long) fixed + reserved > usable) {
            throw new IllegalStateException(
                    "Agent '%s' does not fit on model '%s': its system prompt, skills, tool schemas and output format take %d tokens and %d are reserved for the reply and tool results, but only %d are usable. Raise the model's num-ctx or fill-ratio, lower max-tokens, or trim the pack"
                            .formatted(agent, model, fixed, reserved, usable));
        }
        return new ContextBudget(usable, fixed, reserved);
    }

    /** For agents built without a model profile, such as in unit tests. */
    public static ContextBudget unbounded() {
        return new ContextBudget(Integer.MAX_VALUE / 2, 0, 0);
    }

    /** The most tokens a single request may hold: the usable tokens less those reserved. */
    public int promptCeiling() {
        return this.usable - this.reserved;
    }

    /**
     * Tokens left for memory once the task input is counted; negative when the task input alone
     * does not fit.
     */
    public int availableForMemory(int taskTokens) {
        return this.usable - this.fixed - this.reserved - taskTokens;
    }
}
