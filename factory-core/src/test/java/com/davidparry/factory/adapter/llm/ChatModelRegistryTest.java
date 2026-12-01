package com.davidparry.factory.adapter.llm;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;

import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ChatModelRegistryTest {

    @Test
    void returnsTheModelRegisteredForAProvider() {
        ChatModel anthropic = ScriptedChatModel.scripted();
        ChatModel ollama = ScriptedChatModel.scripted();
        ChatModelRegistry registry = new ChatModelRegistry(
                Map.of(ModelProvider.ANTHROPIC, anthropic, ModelProvider.OLLAMA, ollama));

        assertThat(registry.require(ModelProvider.ANTHROPIC)).isSameAs(anthropic);
        assertThat(registry.require(ModelProvider.OLLAMA)).isSameAs(ollama);
    }

    @Test
    void explainsWhichProvidersAreActuallyAvailable() {
        ChatModelRegistry registry = new ChatModelRegistry(
                Map.of(ModelProvider.OLLAMA, ScriptedChatModel.scripted()));

        assertThatIllegalStateException().isThrownBy(() -> registry.require(ModelProvider.ANTHROPIC))
                .withMessageContaining("ANTHROPIC")
                .withMessageContaining("OLLAMA")
                .withMessageContaining("spring.ai.model.chat");
    }

    @Test
    void reportsNoProvidersWhenNoneAreConfigured() {
        assertThat(new ChatModelRegistry(Map.of()).available()).isEmpty();
    }
}
