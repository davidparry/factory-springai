package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The user message the planner built, and what it kept and left out.
 *
 * @param memoryBudget the tokens memory could take after the system prompt, the task and the reserve
 * @param fingerprint identifies the candidates and the room they competed for; a retry whose
 *        fingerprint matches may reuse {@code selection} instead of asking the selector again
 * @param selection the selector's accepted choice, or {@code null} when none was used
 */
public record ContextPlan(String userMessage, List<String> included, List<String> omitted, int memoryTokens,
        int memoryBudget, int taskTokens, Outcome outcome, String fingerprint, ContextSelection selection) {

    public ContextPlan {
        Objects.requireNonNull(userMessage, "userMessage");
        included = List.copyOf(included);
        omitted = List.copyOf(omitted);
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(fingerprint, "fingerprint");
    }

    public int estimatedTokens() {
        return this.memoryTokens + this.taskTokens;
    }

    /** How the memory was chosen. */
    public enum Outcome {

        /** Every eligible entry fit. */
        FIT,

        /** Memory overflowed and the selector's choice was used. */
        SELECTED,

        /** Memory overflowed and the deterministic fill decided. */
        FALLBACK;

        /** The meter's outcome tag. */
        public String code() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
