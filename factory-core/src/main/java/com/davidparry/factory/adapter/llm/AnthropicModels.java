package com.davidparry.factory.adapter.llm;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.ai.anthropic.AnthropicCacheTtl;

import com.embabel.agent.anthropic.AnthropicCachingConfig;
import com.embabel.agent.anthropic.AnthropicCachingConfigKt;
import com.embabel.agent.anthropic.AnthropicModelFactory;
import com.embabel.agent.spi.LlmService;
import com.embabel.chat.MessageRole;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.PricingModel;
import com.embabel.common.ai.model.Thinking;

/**
 * Claude models through Embabel's {@link AnthropicModelFactory}. Effort becomes a thinking budget,
 * and {@code prompt-cache} becomes Embabel's Anthropic caching.
 */
public final class AnthropicModels implements ProviderModels {

    static final Map<String, Integer> THINKING = Map.of("low", 1024, "medium", 4096, "high", 16000);

    private final AnthropicModelFactory factory;

    public AnthropicModels(AnthropicModelFactory factory) {
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    public ModelProvider provider() {
        return ModelProvider.ANTHROPIC;
    }

    @Override
    public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
        return this.factory.build(settings.model(), null, "anthropic", pricing, null);
    }

    @Override
    public LlmOptions tune(LlmOptions options, ModelSettings settings) {
        LlmOptions tuned = options;
        if (settings.effort() != null) {
            int budget = THINKING.get(settings.effort());
            if (settings.maxTokens() != null && budget >= settings.maxTokens()) {
                throw new IllegalStateException("%s's %s effort thinks for %d tokens, which leaves nothing of max-tokens %d"
                        .formatted(settings.model(), settings.effort(), budget, settings.maxTokens()));
            }
            tuned = tuned.withThinking(Thinking.withTokenBudget(budget));
        }
        PromptCache cache = settings.promptCache() == null ? PromptCache.OFF : settings.promptCache();
        if (cache != PromptCache.OFF) {
            Map<MessageRole, AnthropicCacheTtl> ttls = new HashMap<>();
            if ("1h".equals(settings.promptCacheTtl())) {
                for (MessageRole role : MessageRole.values()) {
                    ttls.put(role, AnthropicCacheTtl.ONE_HOUR);
                }
            }
            tuned = AnthropicCachingConfigKt.withAnthropicCaching(tuned, new AnthropicCachingConfig(true, true,
                    cache == PromptCache.CONVERSATION, new HashMap<>(), ttls));
        }
        return tuned;
    }
}
