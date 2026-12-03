package com.davidparry.factory.adapter.llm;

import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheTtl;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.web.client.RestClient;

import com.embabel.agent.anthropic.AnthropicCachingConfig;
import com.embabel.agent.anthropic.AnthropicCachingConfigKt;
import com.embabel.agent.anthropic.AnthropicModelFactory;
import com.embabel.chat.MessageRole;
import com.embabel.common.ai.model.LlmOptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class AnthropicModelsTest {

    private final AnthropicModels models = new AnthropicModels(new AnthropicModelFactory("not-set", null,
            AnthropicModelFactory.VALIDATION_MODEL, ObservationRegistry.NOOP,
            new DefaultListableBeanFactory().getBeanProvider(RestClient.Builder.class)));

    @Test
    void anEffortThatLeavesNothingOfMaxTokensIsRefused() {
        ModelSettings settings = new ModelSettings(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", null, null, null,
                null, 8000, "high", null, null, null, null, null);

        assertThatIllegalStateException().isThrownBy(() -> this.models.tune(new LlmOptions(), settings))
                .withMessage("claude-sonnet-5-5's high effort thinks for 16000 tokens, which leaves nothing of "
                        + "max-tokens 8000");
    }

    @Test
    void effortThinksForItsBudgetAndTheConversationCacheKeepsEveryMessageForAnHour() {
        ModelSettings settings = new ModelSettings(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", null, null, null,
                null, 8000, "low", null, null, PromptCache.CONVERSATION, "1h", null);

        LlmOptions tuned = this.models.tune(new LlmOptions(), settings);

        assertThat(tuned.getThinking().getTokenBudget()).isEqualTo(1024);
        AnthropicCachingConfig caching = AnthropicCachingConfigKt.getAnthropicCaching(tuned);
        assertThat(caching.getSystemPrompt()).isTrue();
        assertThat(caching.getConversationHistory()).isTrue();
        assertThat(caching.getMessageTypeTtls()).hasSize(MessageRole.values().length)
                .containsValue(AnthropicCacheTtl.ONE_HOUR)
                .doesNotContainValue(AnthropicCacheTtl.FIVE_MINUTES);
    }

    @Test
    void theSystemCacheKeepsTheDefaultLifetime() {
        ModelSettings settings = new ModelSettings(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", null, null, null,
                null, null, null, null, null, PromptCache.SYSTEM, null, null);

        AnthropicCachingConfig caching = AnthropicCachingConfigKt.getAnthropicCaching(this.models.tune(new LlmOptions(),
                settings));

        assertThat(caching.getConversationHistory()).isFalse();
        assertThat(caching.getMessageTypeTtls()).isEmpty();
    }

    @Test
    void withoutEffortOrCacheTheOptionsAreUnchanged() {
        LlmOptions options = new LlmOptions();

        assertThat(this.models.tune(options, ModelSettings.of(ModelProvider.ANTHROPIC, "claude-haiku-5")))
                .isSameAs(options);
        assertThat(this.models.provider()).isEqualTo(ModelProvider.ANTHROPIC);
    }
}
