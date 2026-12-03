package com.davidparry.factory.adapter.longterm;

import java.util.Objects;
import java.util.function.Supplier;

import com.embabel.agent.api.common.Ai;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.ModelSelectionCriteria;

/**
 * Embabel's {@link Ai}, taken afresh for every call. Each {@code Ai} Spring hands out runs its calls
 * in a process of its own, which keeps every call it makes; a DICE component that lives as long as
 * the application would otherwise hold one process's calls forever.
 */
public final class FreshAi implements Ai {

    private final Supplier<Ai> ais;

    public FreshAi(Supplier<Ai> ais) {
        this.ais = Objects.requireNonNull(ais, "ais");
    }

    @Override
    public EmbeddingService withEmbeddingService(ModelSelectionCriteria criteria) {
        return this.ais.get().withEmbeddingService(criteria);
    }

    @Override
    public PromptRunner withLlm(LlmOptions llm) {
        return this.ais.get().withLlm(llm);
    }
}
