package com.davidparry.factory.adapter.llm;

import org.junit.jupiter.api.Test;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.responses.OpenAiResponsesChatOptions;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.Thinking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class OpenAiSupportTest {

    private static final ModelProfile REASONING = ModelProfile.builder("gpt-6.1-sol").contextWindow(1_050_000)
            .maxOutputTokens(128_000).thinking(Thinking.ALWAYS).sampling(false).build();

    private static final ModelProfile SAMPLED = ModelProfile.builder("gpt-4.1").contextWindow(1_047_576)
            .maxOutputTokens(32_768).build();

    @Test
    void withNoChatModelTheShippedResponsesApiTakesMaxOutputTokensAndNoSeed() {
        OpenAiSupport support = new OpenAiSupport(null);
        ResolvedModel resolved = new ResolvedModel(ModelRole.REVIEW, ModelProvider.OPENAI, "gpt-6.1-sol", REASONING,
                8000, null, null, null, 3, null, null, null, null);

        OpenAiResponsesChatOptions options = (OpenAiResponsesChatOptions) support.options(resolved).build();

        assertThat(support.keys()).isEmpty();
        assertThat(options.getModel()).isEqualTo("gpt-6.1-sol");
        assertThat(options.getMaxOutputTokens()).isEqualTo(8000);
    }

    @Test
    void chatCompletionsStillSendsMaxCompletionTokensForAReasoningModelAndKeepsASeed() {
        OpenAiSupport support = new OpenAiSupport(mock(OpenAiChatModel.class));
        ResolvedModel reasoning = new ResolvedModel(ModelRole.REVIEW, ModelProvider.OPENAI, "gpt-6.1-sol", REASONING,
                8000, null, null, null, null, null, null, null, null);
        ResolvedModel sampled = new ResolvedModel(ModelRole.DESIGN, ModelProvider.OPENAI, "gpt-4.1", SAMPLED, 2000, 0.4,
                0.8, null, 11, null, null, null, null);

        OpenAiChatOptions reasoningOptions = (OpenAiChatOptions) support.options(reasoning).build();
        OpenAiChatOptions sampledOptions = (OpenAiChatOptions) support.options(sampled).build();

        assertThat(support.keys()).containsExactly("seed");
        assertThat(support.chatModel()).isPresent();
        assertThat(reasoningOptions.getMaxCompletionTokens()).isEqualTo(8000);
        assertThat(reasoningOptions.getMaxTokens()).isNull();
        assertThat(sampledOptions.getMaxTokens()).isEqualTo(2000);
        assertThat(sampledOptions.getSeed()).isEqualTo(11);
    }
}
