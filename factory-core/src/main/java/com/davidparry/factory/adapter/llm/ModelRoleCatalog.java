package com.davidparry.factory.adapter.llm;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;

/**
 * The configured layers of model settings: each category's default and fallbacks, and this
 * environment's overrides for single agents. {@link GuardedChatClientFactory} merges each agent's
 * layers from it and checks every model it resolves against the allow-list.
 *
 * <p>Implemented from {@code factory.models} configuration so the LLM adapter does not depend on
 * the configuration package.
 */
public interface ModelRoleCatalog {

    /** {@code factory.models.<category>}: where every agent in the category starts. */
    ModelSettings.Layer category(ModelRole role);

    /** {@code factory.models.<category>.fallbacks}, in the order they are tried. */
    List<ModelSettings.Layer> fallbacksFor(ModelRole role);

    /** {@code factory.models.agents.[id]}, when this environment overrides the agent. */
    Optional<ModelSettings.Layer> agent(AgentId agent);

    /** The agent ids {@code factory.models.agents} names, so a misspelt one can fail startup. */
    Set<String> overriddenAgents();

    /** An agent's layers merged: its category, its pack's {@code llm} block, then this environment. */
    default ModelSettings.Merged settingsFor(AgentId agent, ModelRole role, LlmOptions pack) {
        List<ModelSettings.Layer> layers = new ArrayList<>();
        layers.add(category(role));
        ModelSettings fromPack = ModelSettings.fromPack(agent, pack);
        if (fromPack != null) {
            layers.add(ModelSettings.Layer.pack(agent, fromPack));
        }
        agent(agent).ifPresent(layers::add);
        return ModelSettings.merge(role, layers);
    }

    /** Fails when {@code factory.models.allowed} lists models but not {@code model}. */
    void requireAllowed(String model);
}
