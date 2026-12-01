package com.davidparry.factory.adapter.llm;

import java.util.Locale;
import java.util.Objects;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptCache;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * One model an agent can run on, with everything a call needs: the provider, the profile that
 * bounds it, and the generation options that profile and provider accept.
 *
 * <p>{@code temperature}, {@code topP}, {@code topK} and {@code seed} are {@code null} when the model
 * rejects sampling parameters, and {@code topK}, {@code seed}, {@code effort} and {@code think} are
 * {@code null} when the provider does not take them ({@link ProviderSupport#keys()}). The
 * profile's {@code numCtx} is the window pinned on every request to a provider that takes
 * {@code num-ctx}, and is {@code null} for other providers. {@code role} is the category the model
 * was configured for.
 *
 * <p>{@code promptCache} is what the provider keeps of each prompt: what the agent asked for on a
 * provider that caches on request, and the whole prompt on one that caches every prompt by itself.
 * {@code promptCacheTtl} is how long a write lasts where a request may choose; {@code null} leaves
 * the provider's default.
 */
public record ResolvedModel(ModelRole role, ModelProvider provider, String model, ModelProfile profile, int maxTokens,
        Double temperature, Double topP, Integer topK, Integer seed, String effort, Boolean think,
        PromptCache promptCache, String promptCacheTtl) {

    /** The {@code prompt-cache-ttl} that keeps a write for an hour, which is priced as a long write. */
    static final String HOUR = "1h";

    public ResolvedModel {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(profile, "profile");
        promptCache = promptCache == null ? PromptCache.OFF : promptCache;
    }

    public ResolvedModel(ModelRole role, ModelProvider provider, String model, ModelProfile profile, int maxTokens,
            Double temperature, String effort) {
        this(role, provider, model, profile, maxTokens, temperature, null, null, null, effort, null, null, null);
    }

    public Integer numCtx() {
        return this.profile.numCtx();
    }

    /** Whether a call may write its prompt to the provider's cache. */
    public boolean caches() {
        return this.promptCache != PromptCache.OFF;
    }

    /**
     * The most a call of about {@code promptTokens} with a reply of up to {@code outputTokens} may
     * cost, in micro-dollars; 0 when unpriced. A call that caches may write its whole prompt to the
     * cache, so its prompt is priced at the dearer of a fresh read and a write.
     */
    public long worstCostMicros(long promptTokens, long outputTokens) {
        long fresh = this.profile.costMicros(PromptUsage.uncached(promptTokens), outputTokens);
        if (!caches()) {
            return fresh;
        }
        PromptUsage written = HOUR.equals(this.promptCacheTtl) ? new PromptUsage(0, 0, 0, promptTokens)
                : new PromptUsage(0, 0, promptTokens, 0);
        return Math.max(fresh, this.profile.costMicros(written, outputTokens));
    }

    /**
     * {@code provider:model}: what cooldowns, reported headroom and limit checks are kept by. Budgets
     * and the token ledger keep spend by the model id alone.
     */
    public String key() {
        return this.provider.name().toLowerCase(Locale.ROOT) + ":" + this.model;
    }
}
