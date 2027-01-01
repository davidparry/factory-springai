package com.davidparry.factory.adapter.llm;

import java.util.Optional;

import com.anthropic.core.JsonMissing;
import com.anthropic.models.messages.CacheCreation;
import com.openai.models.completions.CompletionUsage;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.DefaultUsage;

import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.testsupport.OfflineProviders;

import static org.assertj.core.api.Assertions.assertThat;

/** How each provider's usage splits a prompt into what was read fresh, read from the cache and written to it. */
class ProviderPromptUsageTest {

    @Test
    void anthropicCountsTheCacheBesideItsInputTokens() {
        DefaultUsage usage = new DefaultUsage(300, 50, 350, null, 9000L, 1200L);

        assertThat(OfflineProviders.of(ModelProvider.ANTHROPIC).promptUsage(usage))
                .as("without the SDK's usage every write is a five-minute one")
                .isEqualTo(new PromptUsage(300, 9000, 1200, 0));
    }

    /**
     * {@link AnthropicSupport} takes from the SDK's own usage how many cache writes last an hour
     * rather than five minutes.
     */
    @Test
    void anthropicsOwnUsageSaysWhichWritesLastAnHour() {
        assertThat(OfflineProviders.of(ModelProvider.ANTHROPIC)
                .promptUsage(new DefaultUsage(300, 50, 350, anthropicReported(), 9000L, 1200L)))
                .isEqualTo(new PromptUsage(300, 9000, 200, 1000));
    }

    @Test
    void anthropicsOwnInputTokensWinWhenSpringAiFoldsTheCacheIntoItsPromptTokens() {
        assertThat(OfflineProviders.of(ModelProvider.ANTHROPIC)
                .promptUsage(new DefaultUsage(10_500, 50, 10_550, anthropicReported(), 9000L, 1200L)))
                .as("the cache is counted once").isEqualTo(new PromptUsage(300, 9000, 200, 1000));
    }

    @Test
    void anthropicsOwnUsageWithoutItsInputCountLeavesSpringAisCounts() {
        com.anthropic.models.messages.Usage partial = anthropicReported().toBuilder()
                .inputTokens(JsonMissing.of())
                .build();

        assertThat(OfflineProviders.of(ModelProvider.ANTHROPIC)
                .promptUsage(new DefaultUsage(300, 50, 350, partial, 9000L, 1200L)))
                .isEqualTo(new PromptUsage(300, 9000, 1200, 0));
    }

    /** 300 tokens read fresh, 9000 from the cache, and 1200 written to it, 1000 of them for an hour. */
    private static com.anthropic.models.messages.Usage anthropicReported() {
        return com.anthropic.models.messages.Usage.builder()
                .inputTokens(300)
                .outputTokens(50)
                .cacheReadInputTokens(9000L)
                .cacheCreationInputTokens(1200L)
                .cacheCreation(CacheCreation.builder().ephemeral5mInputTokens(200).ephemeral1hInputTokens(1000).build())
                .inferenceGeo(Optional.empty())
                .outputTokensDetails(Optional.empty())
                .serverToolUse(Optional.empty())
                .serviceTier(Optional.empty())
                .speed(Optional.empty())
                .build();
    }

    @Test
    void anthropicWithoutCacheFieldsReadsTheWholePromptFresh() {
        assertThat(OfflineProviders.of(ModelProvider.ANTHROPIC).promptUsage(new DefaultUsage(800, 5, 805)))
                .isEqualTo(PromptUsage.uncached(800));
        assertThat(OfflineProviders.of(ModelProvider.ANTHROPIC).promptUsage(new DefaultUsage(null, 5, null)))
                .isEqualTo(PromptUsage.NONE);
    }

    @Test
    void openAiCountsTheCacheInsideItsPromptTokens() {
        CompletionUsage reported = CompletionUsage.builder()
                .promptTokens(10_000)
                .completionTokens(50)
                .totalTokens(10_050)
                .promptTokensDetails(CompletionUsage.PromptTokensDetails.builder().cachedTokens(8000)
                        .cacheWriteTokens(1500).build())
                .build();

        assertThat(OfflineProviders.of(ModelProvider.OPENAI)
                .promptUsage(new DefaultUsage(10_000, 50, 10_050, reported, 8000L, null)))
                .isEqualTo(new PromptUsage(500, 8000, 1500, 0));
    }

    @Test
    void openAiWithoutItsOwnUsageKnowsOnlyTheReads() {
        assertThat(OfflineProviders.of(ModelProvider.OPENAI)
                .promptUsage(new DefaultUsage(10_000, 50, 10_050, null, 8000L, null)))
                .isEqualTo(new PromptUsage(2000, 8000, 0, 0));
    }

    @Test
    void theResponsesApiCountsCacheWritesFromSpringAisUsage() {
        assertThat(OfflineProviders.of(ModelProvider.OPENAI)
                .promptUsage(new DefaultUsage(10_000, 50, 10_050, new Object(), 8000L, 1500L)))
                .isEqualTo(new PromptUsage(500, 8000, 1500, 0));
    }

    @Test
    void openAiNeverCountsMoreCachedTokensThanThePromptHeld() {
        CompletionUsage reported = CompletionUsage.builder()
                .promptTokens(1000)
                .completionTokens(0)
                .totalTokens(1000)
                .promptTokensDetails(CompletionUsage.PromptTokensDetails.builder().cacheWriteTokens(500).build())
                .build();

        assertThat(OfflineProviders.of(ModelProvider.OPENAI)
                .promptUsage(new DefaultUsage(1000, 0, 1000, reported, 1200L, null)))
                .isEqualTo(new PromptUsage(0, 1000, 0, 0));
    }

    @Test
    void ollamaReportsNoCacheSoItsWholePromptIsFresh() {
        assertThat(OfflineProviders.of(ModelProvider.OLLAMA).promptUsage(new DefaultUsage(4096, 10, 4106)))
                .isEqualTo(PromptUsage.uncached(4096));
    }
}
