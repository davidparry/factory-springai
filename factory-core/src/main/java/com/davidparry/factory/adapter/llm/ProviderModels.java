package com.davidparry.factory.adapter.llm;

import com.embabel.agent.spi.LlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;

/**
 * Builds Embabel {@link LlmService}s for one provider, from the factory's model settings. A
 * provider whose key or URL is not configured has no bean, and a model on it fails startup.
 */
public interface ProviderModels {

    ModelProvider provider();

    /** The service that calls {@code settings}' model, priced at {@code pricing}. */
    LlmService<?> build(ModelSettings settings, PricingModel pricing);

    /**
     * Fails startup when this provider cannot serve {@code settings}, saying what to change, where
     * {@code where} names the setting. Most providers check nothing, and their calls fail instead.
     */
    default void check(ModelSettings settings, String where) {
    }

    /**
     * {@code options} with what only this provider understands of {@code settings}, such as prompt
     * caching or reasoning effort. Most providers add nothing.
     */
    default LlmOptions tune(LlmOptions options, ModelSettings settings) {
        return options;
    }
}
