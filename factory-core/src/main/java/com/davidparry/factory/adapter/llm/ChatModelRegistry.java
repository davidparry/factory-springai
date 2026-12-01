package com.davidparry.factory.adapter.llm;

import java.util.Map;
import java.util.Set;

import org.springframework.ai.chat.model.ChatModel;

/**
 * Looks up the {@link ChatModel} bean for a provider, among those the providers' starters
 * configured. {@link GuardedChatClientFactory} builds each model's chat client on it.
 *
 * <p>This is not an agent catalog. An agent is a task (prompt, skills, tools, typed I/O) that
 * <em>uses</em> a model; this type only answers "which Spring AI {@code ChatModel} backs this
 * vendor?". Several agents can share one entry.
 */
public class ChatModelRegistry {

    private final Map<ModelProvider, ChatModel> models;

    public ChatModelRegistry(Map<ModelProvider, ChatModel> models) {
        this.models = Map.copyOf(models);
    }

    public ChatModel require(ModelProvider provider) {
        ChatModel model = this.models.get(provider);
        if (model == null) {
            throw new IllegalStateException(
                    "No ChatModel is configured for provider %s; available providers are %s. Check that the starter is on the classpath and that spring.ai.model.chat is not pinned to another provider."
                            .formatted(provider, available()));
        }
        return model;
    }

    public Set<ModelProvider> available() {
        return this.models.keySet();
    }
}
