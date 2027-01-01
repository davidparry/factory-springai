package com.davidparry.factory.config;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.PropertySourcesPlaceholdersResolver;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The OpenAI base URL and chat API application.yml ships when {@code OPENAI_BASE_URL} is unset.
 * Every test that calls a provider points the URL elsewhere, so only this sees it. The SDK appends
 * the chat path to the base URL as it is, so without the version the calls miss the API. The
 * shipped chat API is Responses, which is what lets {@code gpt-6.1-sol} call tools.
 */
class ProviderBaseUrlTest {

    @Test
    void openAisDefaultBaseUrlEndsInTheApiVersionAndTheChatApiIsResponses() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader().load("application.yml",
                new ClassPathResource("application.yml"));
        Binder yaml = new Binder(ConfigurationPropertySources.from(sources),
                new PropertySourcesPlaceholdersResolver(sources));

        assertThat(yaml.bind("spring.ai.openai.base-url", String.class).get()).isEqualTo("https://api.openai.com/v1");
        assertThat(yaml.bind("spring.ai.openai.chat.api", String.class).get()).isEqualTo("responses");
    }
}
