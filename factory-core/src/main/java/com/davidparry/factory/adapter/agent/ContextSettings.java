package com.davidparry.factory.adapter.agent;

/**
 * The {@code factory.context} limits: how much room every agent budget sets aside besides its
 * prompt and reply, and when an Ollama call that read far fewer prompt tokens than estimated counts
 * as truncated.
 *
 * @param toolResultMaxTokens a tool result is cut to this many tokens before the model sees it
 * @param reservedToolCalls tool results an agent with tools reserves room for in each call
 * @param safetyMarginTokens slack for estimate error and the provider's chat template
 * @param truncationRatio an Ollama call that reports fewer prompt tokens than this share of the
 *        estimate was silently cut
 * @param truncationMinTokens prompts smaller than this are too small to judge truncation on
 */
public record ContextSettings(int toolResultMaxTokens, int reservedToolCalls, int safetyMarginTokens,
        double truncationRatio, int truncationMinTokens) {

    public ContextSettings {
        if (toolResultMaxTokens < 1 || reservedToolCalls < 0 || safetyMarginTokens < 0 || truncationMinTokens < 0) {
            throw new IllegalArgumentException("factory.context limits must not be negative, and tool-result-max-tokens must be positive");
        }
        if (!(truncationRatio > 0 && truncationRatio < 1)) {
            throw new IllegalArgumentException(
                    "factory.context.truncation-ratio must be between 0 and 1, not " + truncationRatio);
        }
    }

    /** The value each {@code factory.context} key left unset takes. */
    public static ContextSettings defaults() {
        return new ContextSettings(1000, 2, 256, 0.5, 256);
    }
}
