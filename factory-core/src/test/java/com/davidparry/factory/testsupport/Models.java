package com.davidparry.factory.testsupport;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.domain.model.PromptCache;

/**
 * Builds one layer of {@link ModelSettings} a key at a time:
 * {@code Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).settings()}.
 */
public final class Models {

    private ModelProvider provider;

    private String model;

    private Double temperature;

    private Double topP;

    private Integer topK;

    private Integer seed;

    private Integer maxTokens;

    private String effort;

    private Integer numCtx;

    private Boolean think;

    private PromptCache promptCache;

    private String promptCacheTtl;

    private Models(ModelProvider provider, String model) {
        this.provider = provider;
        this.model = model;
    }

    public static Models anthropic(String model) {
        return new Models(ModelProvider.ANTHROPIC, model);
    }

    public static Models ollama(String model) {
        return new Models(ModelProvider.OLLAMA, model);
    }

    public static Models openAi(String model) {
        return new Models(ModelProvider.OPENAI, model);
    }

    /** A layer that names no model, such as an override that only changes keys. */
    public static Models keys() {
        return new Models(null, null);
    }

    public Models provider(ModelProvider provider) {
        this.provider = provider;
        return this;
    }

    public Models model(String model) {
        this.model = model;
        return this;
    }

    public Models temperature(double temperature) {
        this.temperature = temperature;
        return this;
    }

    public Models topP(double topP) {
        this.topP = topP;
        return this;
    }

    public Models topK(int topK) {
        this.topK = topK;
        return this;
    }

    public Models seed(int seed) {
        this.seed = seed;
        return this;
    }

    public Models maxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
        return this;
    }

    public Models effort(String effort) {
        this.effort = effort;
        return this;
    }

    public Models numCtx(int numCtx) {
        this.numCtx = numCtx;
        return this;
    }

    public Models think(boolean think) {
        this.think = think;
        return this;
    }

    public Models promptCache(PromptCache promptCache) {
        this.promptCache = promptCache;
        return this;
    }

    public Models promptCacheTtl(String promptCacheTtl) {
        this.promptCacheTtl = promptCacheTtl;
        return this;
    }

    public ModelSettings settings() {
        return new ModelSettings(this.provider, this.model, this.temperature, this.topP, this.topK, this.seed,
                this.maxTokens, this.effort, this.numCtx, this.think, this.promptCache, this.promptCacheTtl);
    }
}
