package com.davidparry.factory.adapter.llm;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.observation.AdvisorObservationConvention;
import org.springframework.ai.chat.client.observation.ChatClientObservationConvention;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientBuilderConfigurer;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.ResolvableType;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.OfflineProviders;

/**
 * The model layers {@code factory.models} would bind, named the way it names them, for tests that
 * build a {@link GuardedChatClientFactory} by hand. Every model is allowed unless {@link #allowOnly}
 * names the ones that are.
 */
final class StubCatalog implements ModelRoleCatalog {

    static final ModelProfiles PROFILES =
            ModelProfiles.load(new DefaultResourceLoader().getResource(ModelProfiles.SEEDS), Map.of());

    private final Map<ModelRole, ModelSettings> categories = new EnumMap<>(ModelRole.class);

    private final Map<ModelRole, List<ModelSettings>> fallbacks = new EnumMap<>(ModelRole.class);

    private final Map<String, ModelSettings> agents = new LinkedHashMap<>();

    private Set<String> allowed;

    private StubCatalog(ModelSettings design, ModelSettings decision) {
        this.categories.put(ModelRole.DESIGN, design);
        this.categories.put(ModelRole.REVIEW, design);
        this.categories.put(ModelRole.DECISION, decision);
    }

    static StubCatalog of(ModelSettings design, ModelSettings decision) {
        return new StubCatalog(design, decision);
    }

    StubCatalog fallback(ModelRole role, ModelSettings settings) {
        this.fallbacks.computeIfAbsent(role, key -> new ArrayList<>()).add(settings);
        return this;
    }

    StubCatalog agent(AgentId agent, ModelSettings settings) {
        this.agents.put(agent.value(), settings);
        return this;
    }

    StubCatalog allowOnly(String... models) {
        this.allowed = Set.of(models);
        return this;
    }

    @Override
    public ModelSettings.Layer category(ModelRole role) {
        return ModelSettings.Layer.category(role, this.categories.get(role));
    }

    @Override
    public List<ModelSettings.Layer> fallbacksFor(ModelRole role) {
        List<ModelSettings> configured = this.fallbacks.getOrDefault(role, List.of());
        List<ModelSettings.Layer> layers = new ArrayList<>();
        for (int i = 0; i < configured.size(); i++) {
            layers.add(ModelSettings.Layer.yaml("%s.fallbacks[%d]".formatted(category(role).name(), i),
                    configured.get(i)));
        }
        return layers;
    }

    @Override
    public Optional<ModelSettings.Layer> agent(AgentId agent) {
        return Optional.ofNullable(this.agents.get(agent.value())).map(
                settings -> ModelSettings.Layer.yaml("factory.models.agents.[%s]".formatted(agent.value()), settings));
    }

    @Override
    public Set<String> overriddenAgents() {
        return this.agents.keySet();
    }

    @Override
    public void requireAllowed(String model) {
        if (this.allowed != null && !this.allowed.contains(model)) {
            throw new IllegalStateException("Model '%s' is not allowed; allowed models are %s".formatted(model,
                    this.allowed));
        }
    }

    /** A factory over this catalog, the seeded profiles and {@code models}. */
    GuardedChatClientFactory factory(Map<ModelProvider, ChatModel> models) {
        return factory(models, PROFILES);
    }

    /** A factory over this catalog, {@code profiles} instead of the seeded ones, and {@code models}. */
    GuardedChatClientFactory factory(Map<ModelProvider, ChatModel> models, ModelProfiles profiles) {
        return factory(models, profiles, OfflineProviders.all());
    }

    /** As {@link #factory(Map, ModelProfiles)}, with {@code providers} instead of the vendors' own. */
    GuardedChatClientFactory factory(Map<ModelProvider, ChatModel> models, ModelProfiles profiles,
            Providers providers) {
        StaticListableBeanFactory beans = new StaticListableBeanFactory();
        return new GuardedChatClientFactory(new ChatModelRegistry(models), providers, this, profiles,
                new ChatClientBuilderConfigurer(), beans.getBeanProvider(ObservationRegistry.class),
                beans.getBeanProvider(ChatClientObservationConvention.class),
                beans.getBeanProvider(AdvisorObservationConvention.class),
                beans.<ToolCallingAdvisor.Builder<?>>getBeanProvider(
                        ResolvableType.forClass(ToolCallingAdvisor.Builder.class)));
    }
}
