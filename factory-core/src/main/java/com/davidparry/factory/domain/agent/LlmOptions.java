package com.davidparry.factory.domain.agent;

import com.davidparry.factory.domain.model.PromptCache;

/**
 * What an agent pack asks of its model in its {@code llm} block. Every key is optional: an unset key
 * falls back to the agent's {@link ModelRole} category, but naming another provider or model drops
 * the category's model keys, such as {@code max-tokens}. Each environment may still override any of
 * them. The provider stays a name here, because only the model adapter knows the providers.
 */
public record LlmOptions(String provider, String model, Double temperature, Double topP, Integer topK, Integer seed,
        Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache,
        String promptCacheTtl) {

    private static final LlmOptions NONE = new LlmOptions(null, null, null, null, null, null, null, null, null, null,
            null, null);

    public LlmOptions {
        provider = blankToNull(provider);
        model = blankToNull(model);
        effort = blankToNull(effort);
        promptCacheTtl = blankToNull(promptCacheTtl);
    }

    /** Options that set no key. */
    public static LlmOptions none() {
        return NONE;
    }

    /** Whether no key is set; blank text counts as unset. */
    public boolean isEmpty() {
        return equals(NONE);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
