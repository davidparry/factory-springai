package com.davidparry.factory.adapter.llm;

import java.util.Locale;
import java.util.Objects;

/**
 * One model as configuration names it, with how to call it. Sampling keys (temperature, top-p,
 * top-k, seed) belong to the agent and follow it onto another model; model keys (max-tokens,
 * effort, num-ctx, think, prompt-cache, prompt-cache-ttl, max-prompt-tokens) belong to the model
 * that set them.
 *
 * @param effort how hard the model thinks: low, medium or high
 * @param numCtx an Ollama model's context window
 * @param think whether an Ollama or ModelJars model thinks before it answers
 * @param maxPromptTokens the largest prompt the model is sent; a larger one fails the step as
 *        {@code context-budget} before it leaves
 */
public record ModelSettings(ModelProvider provider, String model, Double temperature, Double topP, Integer topK,
        Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache,
        String promptCacheTtl, Integer maxPromptTokens) {

    public ModelSettings {
        model = model == null || model.isBlank() ? null : model.strip();
        effort = effort == null || effort.isBlank() ? null : effort.strip().toLowerCase(Locale.ROOT);
        promptCacheTtl = promptCacheTtl == null || promptCacheTtl.isBlank() ? null : promptCacheTtl.strip();
        if (effort != null && !effort.matches("low|medium|high")) {
            throw new IllegalArgumentException("A model's effort is low, medium or high, not " + effort);
        }
    }

    /** {@code model} on {@code provider}, with nothing else set. */
    public static ModelSettings of(ModelProvider provider, String model) {
        return new ModelSettings(provider, model, null, null, null, null, null, null, null, null, null, null, null);
    }

    /**
     * These settings laid over {@code base}: what these set wins. When these name another provider
     * or model, the base's model keys stay behind with the base's model.
     */
    public ModelSettings over(ModelSettings base) {
        Objects.requireNonNull(base, "base");
        boolean moved = (this.provider != null && this.provider != base.provider)
                || (this.model != null && !this.model.equals(base.model));
        if (moved && this.provider != null && this.provider != base.provider && this.model == null) {
            throw new IllegalStateException("Switching the provider to %s needs a model too"
                    .formatted(this.provider.name().toLowerCase(Locale.ROOT)));
        }
        ModelSettings kept = moved ? base.samplingOnly() : base;
        return new ModelSettings(pick(this.provider, kept.provider), pick(this.model, kept.model),
                pick(this.temperature, kept.temperature), pick(this.topP, kept.topP), pick(this.topK, kept.topK),
                pick(this.seed, kept.seed), pick(this.maxTokens, kept.maxTokens), pick(this.effort, kept.effort),
                pick(this.numCtx, kept.numCtx), pick(this.think, kept.think), pick(this.promptCache, kept.promptCache),
                pick(this.promptCacheTtl, kept.promptCacheTtl), pick(this.maxPromptTokens, kept.maxPromptTokens));
    }

    /** These settings with the sampling keys of {@code agent} instead of their own. */
    public ModelSettings sampledAs(ModelSettings agent) {
        return new ModelSettings(this.provider, this.model, pick(agent.temperature, this.temperature),
                pick(agent.topP, this.topP), pick(agent.topK, this.topK), pick(agent.seed, this.seed), this.maxTokens,
                this.effort, this.numCtx, this.think, this.promptCache, this.promptCacheTtl, this.maxPromptTokens);
    }

    /** Whether any sampling key is set. */
    public boolean samples() {
        return this.temperature != null || this.topP != null || this.topK != null || this.seed != null;
    }

    /** The provider and model, ready to call: both are set. */
    public ModelSettings requireComplete(String where) {
        if (this.provider == null || this.model == null) {
            throw new IllegalStateException(where + " needs both a provider and a model");
        }
        return this;
    }

    private ModelSettings samplingOnly() {
        return new ModelSettings(this.provider, this.model, this.temperature, this.topP, this.topK, this.seed, null,
                null, null, null, null, null, null);
    }

    private static <T> T pick(T value, T fallback) {
        return value != null ? value : fallback;
    }
}
