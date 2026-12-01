package com.davidparry.factory.adapter.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.ObjectMappers;
import com.anthropic.models.models.ModelInfo;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnthropicLimitsSourceTest {

    private final AnthropicClient client = mock(AnthropicClient.class, RETURNS_DEEP_STUBS);

    private final AnthropicLimitsSource source = new AnthropicLimitsSource(this.client);

    @Test
    void anAliasResolvesToItsSnapshotWithItsLimitsAndCapabilities() throws Exception {
        answers("claude-sonnet-4-5", """
                {"id": "claude-sonnet-4-5-20250929", "type": "model", "display_name": "Claude Sonnet 4.5",
                 "created_at": "2025-09-29T00:00:00Z", "max_input_tokens": 200000, "max_tokens": 64000,
                 "capabilities": {"thinking": {"supported": true}, "structured_outputs": {"supported": false},
                                  "effort": {"supported": true}}}
                """);

        assertThat(this.source.provider()).isEqualTo(ModelProvider.ANTHROPIC);
        assertThat(this.source.discover("claude-sonnet-4-5")).hasValueSatisfying(limits -> {
            assertThat(limits.id()).isEqualTo("claude-sonnet-4-5-20250929");
            assertThat(limits.contextWindow()).isEqualTo(200_000);
            assertThat(limits.maxOutputTokens()).isEqualTo(64_000);
            assertThat(limits.capabilities()).containsExactlyInAnyOrder("effort", "thinking");
        });
    }

    @Test
    void aCapabilityTheReplyLeavesOutIsUnknownAndAHugeLimitIsCapped() throws Exception {
        answers("claude-next", """
                {"id": "claude-next", "type": "model", "display_name": "Claude Next",
                 "created_at": "2026-01-01T00:00:00Z", "max_input_tokens": 5000000000,
                 "capabilities": {"thinking": {"supported": true}}}
                """);

        assertThat(this.source.discover("claude-next")).hasValueSatisfying(limits -> {
            assertThat(limits.contextWindow()).isEqualTo(Integer.MAX_VALUE);
            assertThat(limits.maxOutputTokens()).isNull();
            assertThat(limits.capabilities()).containsExactly("thinking");
        });
    }

    @Test
    void aReplyWithoutLimitsOrCapabilitiesDiscoversOnlyTheId() throws Exception {
        answers("claude-bare", """
                {"id": "claude-bare", "type": "model", "display_name": "Claude Bare",
                 "created_at": "2026-01-01T00:00:00Z"}
                """);

        assertThat(this.source.discover("claude-bare")).hasValueSatisfying(limits -> {
            assertThat(limits.contextWindow()).isNull();
            assertThat(limits.capabilities()).isEmpty();
        });
    }

    private void answers(String model, String json) throws Exception {
        ModelInfo info = ObjectMappers.jsonMapper().readValue(json, ModelInfo.class);
        when(this.client.models().retrieve(model)).thenReturn(info);
    }
}
