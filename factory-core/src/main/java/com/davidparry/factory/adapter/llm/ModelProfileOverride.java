package com.davidparry.factory.adapter.llm;

import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.Thinking;

/**
 * One model's profile as written in {@code models/profiles.yml} or {@code factory.models.profiles}.
 * Every field is optional, so an override changes only the fields it names.
 */
public record ModelProfileOverride(Integer contextWindow, Integer maxOutputTokens, Integer numCtx, Double fillRatio,
        Integer maxPromptTokens, Double tokenMultiplier, Boolean sampling, Thinking thinking,
        Boolean nativeStructuredOutput, Boolean deprecated, Double inputUsdPerMtok, Double outputUsdPerMtok,
        Double cacheReadUsdPerMtok, Double cacheWriteUsdPerMtok, Double cacheWriteLongUsdPerMtok, String digest) {

    /** An override naming no field, as an empty entry in {@code models/profiles.yml} is. */
    static ModelProfileOverride none() {
        return new ModelProfileOverride(null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null);
    }

    /** Fields this override names replace the base's; the rest are kept. */
    public ModelProfile applyTo(ModelProfile base) {
        return new ModelProfile(base.model(), or(this.contextWindow, base.contextWindow()),
                or(this.maxOutputTokens, base.maxOutputTokens()), this.numCtx != null ? this.numCtx : base.numCtx(),
                this.fillRatio != null ? this.fillRatio : base.fillRatio(),
                this.maxPromptTokens != null ? this.maxPromptTokens : base.maxPromptTokens(),
                or(this.tokenMultiplier, base.tokenMultiplier()), or(this.sampling, base.sampling()),
                this.thinking != null ? this.thinking : base.thinking(),
                or(this.nativeStructuredOutput, base.nativeStructuredOutput()), or(this.deprecated, base.deprecated()),
                or(this.inputUsdPerMtok, base.inputUsdPerMtok()), or(this.outputUsdPerMtok, base.outputUsdPerMtok()),
                or(this.cacheReadUsdPerMtok, base.cacheReadUsdPerMtok()),
                or(this.cacheWriteUsdPerMtok, base.cacheWriteUsdPerMtok()),
                or(this.cacheWriteLongUsdPerMtok, base.cacheWriteLongUsdPerMtok()), or(this.digest, base.digest()));
    }

    /** A profile from this entry alone, which therefore has to name the window and the output limit. */
    public ModelProfile toProfile(String model, String source) {
        if (this.contextWindow == null || this.maxOutputTokens == null) {
            throw new IllegalStateException(
                    "The profile for model '%s' in %s needs context-window and max-output-tokens".formatted(model,
                            source));
        }
        ModelProfile base = ModelProfile.builder(model)
                .contextWindow(this.contextWindow)
                .maxOutputTokens(this.maxOutputTokens)
                .build();
        return applyTo(base);
    }

    private static <T> T or(T value, T fallback) {
        return value != null ? value : fallback;
    }
}
