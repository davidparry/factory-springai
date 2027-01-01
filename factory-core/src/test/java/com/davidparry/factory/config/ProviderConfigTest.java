package com.davidparry.factory.config;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.responses.OpenAiResponsesChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.llm.AnthropicSupport;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.OllamaSupport;
import com.davidparry.factory.adapter.llm.OpenAiSupport;
import com.davidparry.factory.adapter.llm.Providers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ProviderConfigTest {

    private final ProviderConfig config = new ProviderConfig();

    @Test
    void openAiPrefersTheResponsesModelAndFallsBackToChatCompletions() {
        OpenAiResponsesChatModel responses = mock(OpenAiResponsesChatModel.class);
        OpenAiChatModel completions = mock(OpenAiChatModel.class);

        OpenAiSupport preferred = this.config.openAiSupport(provider(OpenAiResponsesChatModel.class, responses),
                provider(OpenAiChatModel.class, completions));
        OpenAiSupport fallback = this.config.openAiSupport(provider(OpenAiResponsesChatModel.class),
                provider(OpenAiChatModel.class, completions));
        OpenAiSupport none = this.config.openAiSupport(provider(OpenAiResponsesChatModel.class),
                provider(OpenAiChatModel.class));

        assertThat(preferred.chatModel()).contains(responses);
        assertThat(fallback.chatModel()).contains(completions);
        assertThat(none.chatModel()).isEmpty();
    }

    @Test
    void eachProviderKeepsItsSupportWhenTheStarterConfiguredAModelOrNone() {
        AnthropicChatModel anthropic = mock(AnthropicChatModel.class);
        OllamaChatModel ollama = mock(OllamaChatModel.class);
        OllamaApi api = mock(OllamaApi.class);

        assertThat(this.config.anthropicSupport(provider(AnthropicChatModel.class, anthropic)).chatModel())
                .contains(anthropic);
        assertThat(this.config.anthropicSupport(provider(AnthropicChatModel.class)).chatModel()).isEmpty();
        assertThat(this.config.ollamaSupport(provider(OllamaChatModel.class, ollama), provider(OllamaApi.class, api))
                .chatModel()).contains(ollama);
        assertThat(this.config.ollamaSupport(provider(OllamaChatModel.class), provider(OllamaApi.class)).chatModel())
                .isEmpty();

        Providers providers = this.config.providers(List.of(new AnthropicSupport(null), new OpenAiSupport(null),
                new OllamaSupport(null, null)));
        assertThat(providers.require(ModelProvider.OPENAI)).isInstanceOf(OpenAiSupport.class);
        this.config.ollamaNoTruncation(JsonMapper.builder().build()).customize(RestClient.builder());
    }

    @SafeVarargs
    private static <T> ObjectProvider<T> provider(Class<T> type, T... beans) {
        StaticListableBeanFactory factory = new StaticListableBeanFactory();
        for (int i = 0; i < beans.length; i++) {
            factory.addBean(type.getSimpleName() + i, beans[i]);
        }
        return factory.getBeanProvider(type);
    }
}
