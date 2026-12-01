package com.davidparry.factory.adapter.llm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.observation.AdvisorObservationConvention;
import org.springframework.ai.chat.client.observation.ChatClientObservationConvention;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientBuilderConfigurer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptCache;
import com.davidparry.factory.domain.model.Thinking;

/**
 * Resolves the models an agent may run on and builds a {@link ChatClient.Builder} for each: the
 * right model, options and the auto-registered {@link ToolCallingAdvisor}.
 *
 * <p>Options come from the model's profile, so a model that rejects sampling parameters is never
 * sent one, and every limit a layer sets is checked against what its model can do before the first
 * call is made. Each check names the configuration key that set the value. What a provider takes is
 * its {@link ProviderSupport}'s to say.
 *
 * <p>Prompt, skills and tools are not applied here. Those belong to an agent.
 * {@code ChatClientAgentFactory} specialises the builder this returns.
 */
@Component
public class GuardedChatClientFactory {

    private static final Logger log = LoggerFactory.getLogger(GuardedChatClientFactory.class);

    static final int DEFAULT_MAX_TOKENS = 4096;

    private final ChatModelRegistry registry;

    private final Providers providers;

    private final ModelRoleCatalog roles;

    private final ModelProfiles profiles;

    private final ChatClientBuilderConfigurer builderConfigurer;

    private final ObservationRegistry observationRegistry;

    private final ChatClientObservationConvention chatClientObservationConvention;

    private final AdvisorObservationConvention advisorObservationConvention;

    private final ToolCallingAdvisor.Builder<?> toolCallingAdvisorBuilder;

    private final Map<ModelRole, ResolvedModel> byRole = new ConcurrentHashMap<>();

    private final Map<AgentId, List<ResolvedModel>> byAgent = new ConcurrentHashMap<>();

    GuardedChatClientFactory(ChatModelRegistry registry, Providers providers, ModelRoleCatalog roles,
            ModelProfiles profiles, ChatClientBuilderConfigurer builderConfigurer,
            ObjectProvider<ObservationRegistry> observationRegistry,
            ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention,
            ObjectProvider<AdvisorObservationConvention> advisorObservationConvention,
            ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder) {
        this.registry = registry;
        this.providers = providers;
        this.roles = roles;
        this.profiles = profiles;
        this.builderConfigurer = builderConfigurer;
        this.observationRegistry = observationRegistry.getIfUnique(() -> ObservationRegistry.NOOP);
        this.chatClientObservationConvention = chatClientObservationConvention.getIfUnique();
        this.advisorObservationConvention = advisorObservationConvention.getIfUnique();
        this.toolCallingAdvisorBuilder = toolCallingAdvisorBuilder.getIfUnique();
    }

    public ChatClient.Builder builderFor(ResolvedModel model) {
        ChatModel chatModel = this.registry.require(model.provider());
        ChatClient.Builder builder = ChatClient.builder(chatModel, this.observationRegistry,
                this.chatClientObservationConvention, this.advisorObservationConvention,
                this.toolCallingAdvisorBuilder);
        return this.builderConfigurer.configure(builder).defaultOptions(options(model));
    }

    /**
     * The provider's options for {@code model} with the portable sampling keys on top. Fields left
     * unset are not sent, which is how sampling stays off for models that reject it.
     */
    ChatOptions.Builder<?> options(ResolvedModel model) {
        ChatOptions.Builder<?> builder = this.providers.require(model.provider()).options(model);
        if (model.temperature() != null) {
            builder.temperature(model.temperature());
        }
        if (model.topP() != null) {
            builder.topP(model.topP());
        }
        if (model.topK() != null) {
            builder.topK(model.topK());
        }
        return builder;
    }

    /** The category's default model checked against its profile. Fails with the key to fix if they disagree. */
    public ResolvedModel resolve(ModelRole role) {
        return this.byRole.computeIfAbsent(role,
                category -> check(ModelSettings.merge(category, List.of(this.roles.category(category)))));
    }

    /**
     * The models an agent may run on, in their configured order: its own merged settings, then the
     * category default if the agent chose another model, then the category's fallbacks. A model
     * appears once. Each fallback keeps the agent's sampling keys and brings its own model keys.
     * {@link ModelRouter#order} decides the order of each call.
     */
    public List<ResolvedModel> candidates(AgentId agent, ModelRole role, LlmOptions llm) {
        return this.byAgent.computeIfAbsent(agent, id -> chain(id, role, llm));
    }

    /** Every model resolved so far, once each: category defaults first, then the agents' candidates. */
    public Collection<ResolvedModel> resolvedModels() {
        Map<String, ResolvedModel> distinct = new LinkedHashMap<>();
        Stream.concat(this.byRole.values().stream(), this.byAgent.values().stream().flatMap(List::stream))
                .forEach(model -> distinct.putIfAbsent(model.key(), model));
        return List.copyOf(distinct.values());
    }

    /** Fails when {@code factory.models.agents} names an agent no pack defines, because a typo would do nothing. */
    public void requireKnownAgents(Collection<AgentId> agents) {
        Set<String> known = new TreeSet<>();
        agents.forEach(agent -> known.add(agent.value()));
        List<String> unknown = this.roles.overriddenAgents().stream().filter(id -> !known.contains(id)).sorted()
                .toList();
        if (!unknown.isEmpty()) {
            throw new IllegalStateException("factory.models.agents names %s, but no agent pack has that id; agents are %s"
                    .formatted(unknown, known));
        }
    }

    private List<ResolvedModel> chain(AgentId agent, ModelRole role, LlmOptions llm) {
        ModelSettings.Merged own = this.roles.settingsFor(agent, role, llm);
        List<ModelSettings.Merged> chain = new ArrayList<>();
        chain.add(own);
        chain.add(own.fallbackTo(this.roles.category(role).withoutSampling()));
        this.roles.fallbacksFor(role).forEach(fallback -> chain.add(own.fallbackTo(fallback)));
        Set<String> seen = new HashSet<>();
        List<ResolvedModel> resolved = new ArrayList<>();
        for (ModelSettings.Merged settings : chain) {
            if (seen.add(settings.settings().provider() + ":" + settings.settings().model())) {
                resolved.add(check(settings));
            }
        }
        return List.copyOf(resolved);
    }

    private ResolvedModel check(ModelSettings.Merged merged) {
        ModelSettings configured = merged.settings();
        ModelRole role = merged.role();
        ModelProvider provider = configured.provider();
        String model = configured.model();
        try {
            this.roles.requireAllowed(model);
        }
        catch (IllegalStateException ex) {
            throw new IllegalStateException("%s: %s".formatted(merged.keyOf("model"), ex.getMessage()), ex);
        }
        ModelProfile profile;
        try {
            profile = this.profiles.require(model);
        }
        catch (IllegalStateException ex) {
            throw new IllegalStateException("%s: %s".formatted(merged.keyOf("model"), ex.getMessage()), ex);
        }
        ProviderSupport support = this.providers.require(provider);
        profile = effectiveProfile(merged, profile, support);
        support.requireServable(merged, profile);

        int maxTokens = configured.maxTokens() != null ? configured.maxTokens()
                : Math.min(DEFAULT_MAX_TOKENS, profile.maxOutputTokens());
        if (maxTokens < 1 || maxTokens > profile.maxOutputTokens()) {
            throw new IllegalStateException("%s is %d, but model '%s' produces at most %d output tokens"
                    .formatted(merged.keyOf("max-tokens"), maxTokens, model, profile.maxOutputTokens()));
        }

        Double temperature = null;
        Double topP = null;
        Integer topK = null;
        Integer seed = null;
        if (profile.sampling()) {
            temperature = temperature(merged, role.resolveTemperature(configured.temperature()));
            topP = topP(merged);
            topK = topK(merged, support);
            seed = seed(merged, support);
        }
        else if (role == ModelRole.DECISION) {
            throw new IllegalStateException(
                    "The judge pins temperature to 0 so its verdicts reproduce, but model '%s' rejects sampling parameters; point %s at a model that accepts them"
                            .formatted(model, merged.keyOf("model")));
        }
        else {
            for (String key : ModelSettings.SAMPLING_KEYS) {
                if (configured.get(key) != null) {
                    log.warn("{} is not sent: model '{}' rejects sampling parameters", merged.keyOf(key), model);
                }
            }
        }

        ChatModel chatModel = this.registry.require(provider);
        if (!profile.sampling()) {
            requireNoDefaultSampling(configured, chatModel.getOptions());
        }
        if (profile.deprecated()) {
            log.warn("{} runs on '{}', which its provider has deprecated", merged.keyOf("model"), model);
        }
        PromptCache promptCache = promptCache(merged, profile, support);
        return new ResolvedModel(role, provider, model, profile, maxTokens, temperature, topP, topK, seed,
                effort(merged, support), think(merged, profile, support), promptCache,
                promptCacheTtl(merged, promptCache, support));
    }

    /**
     * {@code num-ctx} is a limit, so it fails when it cannot be applied rather than being believed
     * by the budget and ignored by the provider.
     */
    private ModelProfile effectiveProfile(ModelSettings.Merged merged, ModelProfile profile, ProviderSupport support) {
        ModelSettings configured = merged.settings();
        if (!support.keys().contains("num-ctx")) {
            if (configured.numCtx() != null) {
                throw new IllegalStateException("%s applies only to %s, not %s"
                        .formatted(merged.keyOf("num-ctx"), takenBy("num-ctx"), name(configured.provider())));
            }
            return profile.withNumCtx(null);
        }
        if (configured.numCtx() == null) {
            return profile;
        }
        try {
            return profile.withNumCtx(configured.numCtx());
        }
        catch (IllegalArgumentException ex) {
            throw new IllegalStateException("%s is %d, but model '%s' serves at most %d tokens".formatted(
                    merged.keyOf("num-ctx"), configured.numCtx(), configured.model(), profile.contextWindow()), ex);
        }
    }

    private static Double temperature(ModelSettings.Merged merged, double temperature) {
        if (temperature < 0 || temperature > 2) {
            throw new IllegalStateException("%s is %s; use a value from 0 to 2".formatted(merged.keyOf("temperature"),
                    temperature));
        }
        return temperature;
    }

    private static Double topP(ModelSettings.Merged merged) {
        Double topP = merged.settings().topP();
        if (topP != null && (topP <= 0 || topP > 1)) {
            throw new IllegalStateException("%s is %s; use a value above 0 and at most 1".formatted(merged.keyOf("top-p"),
                    topP));
        }
        return topP;
    }

    private static Integer topK(ModelSettings.Merged merged, ProviderSupport support) {
        Integer topK = merged.settings().topK();
        if (topK == null) {
            return null;
        }
        if (topK < 1) {
            throw new IllegalStateException("%s is %d; use 1 or more".formatted(merged.keyOf("top-k"), topK));
        }
        if (!support.keys().contains("top-k")) {
            log.warn("{} is not sent: {} takes no top-k", merged.keyOf("top-k"), name(support.provider()));
            return null;
        }
        return topK;
    }

    private static Integer seed(ModelSettings.Merged merged, ProviderSupport support) {
        Integer seed = merged.settings().seed();
        if (seed != null && !support.keys().contains("seed")) {
            log.warn("{} is not sent: {} takes no seed", merged.keyOf("seed"), name(support.provider()));
            return null;
        }
        return seed;
    }

    /** Effort is a hint, so a provider without it drops it with a warning and a provider switch keeps working. */
    private String effort(ModelSettings.Merged merged, ProviderSupport support) {
        ModelSettings configured = merged.settings();
        if (configured.effort() == null) {
            return null;
        }
        if (!support.keys().contains("effort")) {
            log.warn("{} applies only to {} and is not sent to {}", merged.keyOf("effort"), takenBy("effort"),
                    name(configured.provider()));
            return null;
        }
        return configured.effort().toLowerCase(Locale.ROOT);
    }

    /** Thinking is switched per request only where the provider takes it, and only for a model that thinks at all. */
    private Boolean think(ModelSettings.Merged merged, ModelProfile profile, ProviderSupport support) {
        ModelSettings configured = merged.settings();
        if (configured.think() == null) {
            return null;
        }
        if (!support.keys().contains("think")) {
            log.warn("{} applies only to {} and is not sent to {}", merged.keyOf("think"), takenBy("think"),
                    name(configured.provider()));
            return null;
        }
        if (profile.thinking() == Thinking.NONE) {
            log.warn("{} is not sent: model '{}' does not think", merged.keyOf("think"), configured.model());
            return null;
        }
        return configured.think();
    }

    /**
     * A provider that caches every prompt by itself is not asked to, and may read or write the whole
     * conversation. A priced model asked to cache needs the cache's own prices, or each cached call
     * would be costed as if read fresh.
     */
    private PromptCache promptCache(ModelSettings.Merged merged, ModelProfile profile, ProviderSupport support) {
        ModelSettings configured = merged.settings();
        if (!support.keys().contains("prompt-cache")) {
            if (configured.promptCache() != null) {
                log.warn("{} is not sent: {} {}", merged.keyOf("prompt-cache"), name(support.provider()),
                        support.cachesByItself() ? "caches every prompt by itself" : "has no prompt cache");
            }
            return support.cachesByItself() ? PromptCache.CONVERSATION : PromptCache.OFF;
        }
        PromptCache asked = configured.promptCache() != null ? configured.promptCache() : PromptCache.OFF;
        boolean hourly = ResolvedModel.HOUR.equalsIgnoreCase(configured.promptCacheTtl());
        if (asked != PromptCache.OFF && profile.priced() && !profile.cachePriced(hourly)) {
            throw new IllegalStateException(
                    "%s is %s, but model '%s' is priced without cache-read-usd-per-mtok and %s, so its cached calls would be costed at its input price; set both in its profile"
                            .formatted(merged.keyOf("prompt-cache"), asked.name().toLowerCase(Locale.ROOT),
                                    configured.model(),
                                    hourly ? "cache-write-long-usd-per-mtok" : "cache-write-usd-per-mtok"));
        }
        return asked;
    }

    /** How long the cache keeps what a call writes, only where the provider lets a call choose. */
    private String promptCacheTtl(ModelSettings.Merged merged, PromptCache cache, ProviderSupport support) {
        ModelSettings configured = merged.settings();
        if (configured.promptCacheTtl() == null) {
            return null;
        }
        if (!support.keys().contains("prompt-cache-ttl")) {
            log.warn("{} applies only to {} and is not sent to {}", merged.keyOf("prompt-cache-ttl"),
                    takenBy("prompt-cache-ttl"), name(configured.provider()));
            return null;
        }
        if (cache == PromptCache.OFF) {
            log.warn("{} is not sent: {} is off", merged.keyOf("prompt-cache-ttl"), merged.keyOf("prompt-cache"));
            return null;
        }
        return configured.promptCacheTtl().toLowerCase(Locale.ROOT);
    }

    /**
     * Spring AI merges per-agent options onto the provider's defaults and cannot unset a field, so a
     * sampling default configured under {@code spring.ai.<provider>.chat.options} would reach a model
     * that rejects it on every call.
     */
    private static void requireNoDefaultSampling(ModelSettings configured, ChatOptions defaults) {
        if (defaults == null) {
            return;
        }
        if (defaults.getTemperature() != null || defaults.getTopP() != null || defaults.getTopK() != null) {
            throw new IllegalStateException(
                    "spring.ai.%s.chat.options sets temperature, top-p or top-k, which model '%s' rejects; remove them"
                            .formatted(name(configured.provider()), configured.model()));
        }
    }

    /** The providers that send {@code key}, the way a message names them: "the ollama provider". */
    private String takenBy(String key) {
        List<String> names = this.providers.all().stream()
                .filter(support -> support.keys().contains(key))
                .map(support -> name(support.provider()))
                .toList();
        if (names.isEmpty()) {
            return "no provider";
        }
        return "the %s provider%s".formatted(String.join(" and ", names), names.size() > 1 ? "s" : "");
    }

    private static String name(ModelProvider provider) {
        return provider.name().toLowerCase(Locale.ROOT);
    }
}
