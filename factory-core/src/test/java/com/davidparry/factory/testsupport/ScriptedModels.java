package com.davidparry.factory.testsupport;

import java.util.Map;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import com.davidparry.factory.adapter.llm.ChatModelRegistry;
import com.davidparry.factory.adapter.llm.ModelProvider;

/**
 * Puts a {@link ScriptedChatModel} behind each provider, so a Spring test composes the real agents
 * and reads the prompts they actually send. Inject them by qualifier: {@code anthropicScript} for
 * design, {@code ollamaScript} for the judge and the memory selector. The limits check each call
 * runs first is answered from the profiles too ({@link OfflineModelLimits}).
 */
@TestConfiguration(proxyBeanMethods = false)
@Import(OfflineModelLimits.class)
public class ScriptedModels {

    @Bean
    ScriptedChatModel anthropicScript() {
        return ScriptedChatModel.scripted();
    }

    @Bean
    ScriptedChatModel ollamaScript() {
        return ScriptedChatModel.scripted();
    }

    @Bean
    @Primary
    ChatModelRegistry scriptedRegistry(@Qualifier("anthropicScript") ScriptedChatModel anthropic,
            @Qualifier("ollamaScript") ScriptedChatModel ollama) {
        return new ChatModelRegistry(Map.<ModelProvider, ChatModel>of(ModelProvider.ANTHROPIC, anthropic,
                ModelProvider.OLLAMA, ollama));
    }
}
