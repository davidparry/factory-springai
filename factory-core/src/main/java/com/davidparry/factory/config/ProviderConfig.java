package com.davidparry.factory.config;

import java.util.List;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.responses.OpenAiResponsesChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.llm.AnthropicSupport;
import com.davidparry.factory.adapter.llm.OllamaNoTruncation;
import com.davidparry.factory.adapter.llm.OllamaSupport;
import com.davidparry.factory.adapter.llm.OpenAiSupport;
import com.davidparry.factory.adapter.llm.ProviderSupport;
import com.davidparry.factory.adapter.llm.Providers;

/**
 * One {@link ProviderSupport} per provider, over whichever chat models auto-configured. A provider
 * whose starter configured no model keeps its support, so its errors are still read, but has no
 * chat model or limits source.
 */
@Configuration(proxyBeanMethods = false)
public class ProviderConfig {

    @Bean
    AnthropicSupport anthropicSupport(ObjectProvider<AnthropicChatModel> model) {
        return new AnthropicSupport(model.getIfAvailable());
    }

    @Bean
    OpenAiSupport openAiSupport(ObjectProvider<OpenAiResponsesChatModel> responses,
            ObjectProvider<OpenAiChatModel> completions) {
        ChatModel model = responses.getIfAvailable();
        if (model == null) {
            model = completions.getIfAvailable();
        }
        return new OpenAiSupport(model);
    }

    @Bean
    OllamaSupport ollamaSupport(ObjectProvider<OllamaChatModel> model, ObjectProvider<OllamaApi> api) {
        return new OllamaSupport(model.getIfAvailable(), api.getIfAvailable());
    }

    @Bean
    Providers providers(List<ProviderSupport> supports) {
        return new Providers(supports);
    }

    /**
     * Adds {@code "truncate": false} to Ollama chat requests, so a prompt over {@code num_ctx} fails
     * the step instead of losing its oldest messages. It applies to the Boot-managed
     * {@code RestClient.Builder} that Ollama's API client is built from.
     */
    @Bean
    RestClientCustomizer ollamaNoTruncation(JsonMapper json) {
        OllamaNoTruncation interceptor = new OllamaNoTruncation(json);
        return builder -> builder.requestInterceptor(interceptor);
    }
}
