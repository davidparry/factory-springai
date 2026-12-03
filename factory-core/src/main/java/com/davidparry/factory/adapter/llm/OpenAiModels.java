package com.davidparry.factory.adapter.llm;

import java.util.Objects;

import com.embabel.agent.openai.OpenAiCompatibleModelFactory;
import com.embabel.agent.openai.OpenAiReasoningEffort;
import com.embabel.agent.spi.LlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;

/** OpenAI models through Embabel's {@link OpenAiCompatibleModelFactory}; effort is the reasoning effort. */
public final class OpenAiModels implements ProviderModels {

    private final OpenAiCompatibleModelFactory factory;

    public OpenAiModels(OpenAiCompatibleModelFactory factory) {
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.OPENAI;
    }

    @Override
    public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
        return this.factory.openAiCompatibleLlm(settings.model(), pricing, "openai", null);
    }

    @Override
    public LlmOptions tune(LlmOptions options, ModelSettings settings) {
        return settings.effort() == null ? options
                : OpenAiReasoningEffort.withOpenAiReasoningEffort(options, settings.effort());
    }
}
