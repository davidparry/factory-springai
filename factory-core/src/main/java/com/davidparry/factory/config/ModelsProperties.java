package com.davidparry.factory.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.ModelProfileOverride;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelRoleCatalog;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.llm.RoutingStrategy;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.PromptCache;

/**
 * Which model each {@link ModelRole} category runs on by default, the models it falls back to, the
 * allow-list of models any agent may use, this environment's overrides of single agents and model
 * profiles, token and dollar budgets, routing, and the check of each model's profile against its
 * provider.
 *
 * <p>The allow-list is the guardrail: it stops a typo or an eager edit pointing the judge at an
 * expensive frontier model, and it fails at startup rather than on the first production request.
 *
 * <p>{@code agents} overrides single agents in this environment, above what their pack's
 * {@code llm} block asks for. {@code profiles} overrides the seeds in {@code models/profiles.yml}
 * field by field. Agent ids with a dot and model ids with a colon need the bracket form:
 * {@code factory.models.agents.[design.components].model},
 * {@code factory.models.profiles.[qwen3:4b-thinking-2507-q4_K_M].num-ctx}.
 *
 * <p>{@code token-budgets} caps the tokens each model may spend per rolling minute, day and month,
 * and {@code cost-budgets} the US dollars at its profile's prices. Spend is counted in this process
 * when {@code factory.spend.backend} is {@code memory}, and across every instance that shares the
 * spend store otherwise.
 * {@code agent-cost-budgets} caps the US dollars one agent may spend on one model, per call and per
 * rolling minute, day and month, on top of that model's own cost budget:
 * {@code factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5].per-call}.
 * {@code routing} sets how long a failed model is left alone and whether a model near its budget
 * yields to the next one.
 *
 * <p>{@code verify-limits} checks each model's profile against what its provider serves, on the
 * model's first call and from {@code /actuator/health}, never at startup.
 * {@code verify-limits-recheck} is how soon a provider that could not be asked, or that had no such
 * model, is asked again; any other result stands until the application restarts.
 *
 * <p>{@code review} is optional. When it is unset, {@link ModelRole#REVIEW} uses the design role's
 * model, strategy and fallbacks.
 *
 * <p>Boot validates the bound record with {@link #validate}, so a missing category or a recheck
 * that is not positive fails startup naming its key.
 */
@ConfigurationProperties("factory.models")
public record ModelsProperties(List<String> allowed, Role design, Role decision, Role review,
        Map<String, ModelProfileOverride> profiles, Map<String, ModelSettings> agents,
        Map<String, TokenBudget> tokenBudgets, Map<String, CostBudget> costBudgets,
        Map<String, Map<String, AgentCostBudget>> agentCostBudgets, RoutingSettings routing, Boolean verifyLimits,
        Duration verifyLimitsRecheck)
        implements ModelRoleCatalog, Validator {

    static final Duration DEFAULT_RECHECK = Duration.ofMinutes(1);

    /**
     * The categories before {@code review} existed. Review stays unset, so {@link ModelRole#REVIEW}
     * uses the design role.
     */
    public ModelsProperties(List<String> allowed, Role design, Role decision,
            Map<String, ModelProfileOverride> profiles, Map<String, ModelSettings> agents,
            Map<String, TokenBudget> tokenBudgets, Map<String, CostBudget> costBudgets,
            Map<String, Map<String, AgentCostBudget>> agentCostBudgets, RoutingSettings routing, Boolean verifyLimits,
            Duration verifyLimitsRecheck) {
        this(allowed, design, decision, null, profiles, agents, tokenBudgets, costBudgets, agentCostBudgets, routing,
                verifyLimits, verifyLimitsRecheck);
    }

    /**
     * Binds {@code factory.models}. Marked so Boot still constructor-binds when the compatibility
     * constructor is present.
     */
    @ConstructorBinding
    public ModelsProperties {
        allowed = (allowed != null) ? List.copyOf(allowed) : List.of();
        profiles = (profiles != null) ? Map.copyOf(profiles) : Map.of();
        agents = (agents != null) ? Map.copyOf(agents) : Map.of();
        tokenBudgets = (tokenBudgets != null) ? Map.copyOf(tokenBudgets) : Map.of();
        costBudgets = (costBudgets != null) ? Map.copyOf(costBudgets) : Map.of();
        agentCostBudgets = (agentCostBudgets != null) ? copyOf(agentCostBudgets) : Map.of();
        routing = (routing != null) ? routing : RoutingSettings.defaults();
        verifyLimits = (verifyLimits != null) ? verifyLimits : Boolean.TRUE;
        verifyLimitsRecheck = (verifyLimitsRecheck != null) ? verifyLimitsRecheck : DEFAULT_RECHECK;
    }

    @Override
    public boolean supports(Class<?> type) {
        return ModelsProperties.class.isAssignableFrom(type);
    }

    @Override
    public void validate(Object target, Errors errors) {
        ModelsProperties properties = (ModelsProperties) target;
        if (properties.design() == null) {
            errors.rejectValue("design", "required", missing(ModelRole.DESIGN));
        }
        if (properties.decision() == null) {
            errors.rejectValue("decision", "required", missing(ModelRole.DECISION));
        }
        if (!properties.verifyLimitsRecheck().isPositive()) {
            errors.rejectValue("verifyLimitsRecheck", "positive",
                    "factory.models.verify-limits-recheck needs a positive duration, not "
                            + properties.verifyLimitsRecheck());
        }
    }

    private static String missing(ModelRole role) {
        return "No model configured for role %s; set %s".formatted(role, path(role));
    }

    private static Map<String, Map<String, AgentCostBudget>> copyOf(Map<String, Map<String, AgentCostBudget>> budgets) {
        Map<String, Map<String, AgentCostBudget>> copy = new HashMap<>();
        budgets.forEach((agent, byModel) -> copy.put(agent, (byModel != null) ? Map.copyOf(byModel) : Map.of()));
        return Map.copyOf(copy);
    }

    public Role forRole(ModelRole role) {
        Role configured = switch (role) {
            case DESIGN -> this.design;
            case REVIEW -> (this.review != null) ? this.review : this.design;
            case DECISION -> this.decision;
        };
        if (configured == null) {
            throw new IllegalStateException(missing(role));
        }
        return configured;
    }

    /** How each configured category orders its models. */
    public Map<ModelRole, RoutingStrategy> strategies() {
        Map<ModelRole, RoutingStrategy> strategies = new EnumMap<>(ModelRole.class);
        if (this.design != null) {
            strategies.put(ModelRole.DESIGN, this.design.strategy());
        }
        Role review = (this.review != null) ? this.review : this.design;
        if (review != null) {
            strategies.put(ModelRole.REVIEW, review.strategy());
        }
        if (this.decision != null) {
            strategies.put(ModelRole.DECISION, this.decision.strategy());
        }
        return strategies;
    }

    @Override
    public ModelSettings.Layer category(ModelRole role) {
        return ModelSettings.Layer.category(role, forRole(role).settings());
    }

    @Override
    public List<ModelSettings.Layer> fallbacksFor(ModelRole role) {
        List<ModelSettings> fallbacks = forRole(role).fallbacks();
        List<ModelSettings.Layer> layers = new ArrayList<>();
        for (int i = 0; i < fallbacks.size(); i++) {
            layers.add(ModelSettings.Layer.yaml("%s.fallbacks[%d]".formatted(path(role), i), fallbacks.get(i)));
        }
        return List.copyOf(layers);
    }

    @Override
    public Optional<ModelSettings.Layer> agent(AgentId agent) {
        return Optional.ofNullable(this.agents.get(agent.value()))
                .map(settings -> ModelSettings.Layer.yaml("factory.models.agents.[%s]".formatted(agent.value()),
                        settings));
    }

    @Override
    public Set<String> overriddenAgents() {
        return this.agents.keySet();
    }

    /**
     * Refuses {@code model} unless {@code factory.models.allowed} lists it. An empty allow-list
     * allows everything, which is the sensible default for local development.
     */
    @Override
    public void requireAllowed(String model) {
        if (!this.allowed.isEmpty() && !this.allowed.contains(model)) {
            throw new IllegalStateException(
                    "Model '%s' is not in factory.models.allowed %s".formatted(model, this.allowed));
        }
    }

    private static String path(ModelRole role) {
        return "factory.models." + role.name().toLowerCase(Locale.ROOT);
    }

    /**
     * A category's default model. {@code effort} is Anthropic's {@code low}, {@code medium},
     * {@code high}, {@code xhigh} or {@code max}. {@code numCtx} is Ollama's per-request window, and
     * for modeljars the window its model is opened with, which sizes its KV cache. {@code think}
     * switches thinking for an Ollama model, and for modeljars picks the chat template with or
     * without the thinking block. {@code promptCache} asks Anthropic to cache
     * each prompt's tools and system prompt ({@code system}) or the conversation too
     * ({@code conversation}), and {@code promptCacheTtl} keeps what it writes {@code 5m} or
     * {@code 1h}. Leave any of them unset to use the provider default or the model profile.
     * {@code fallbacks} are tried when the model an agent runs on is down, rate-limited, refusing
     * the key, missing, disabled by the limits check or out of its token or dollar budget, and
     * {@code strategy} orders the agent's model and its fallbacks before each call: as configured
     * unless it says otherwise.
     */
    public record Role(ModelProvider provider, String model, Double temperature, Double topP, Integer topK,
            Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache,
            String promptCacheTtl, List<ModelSettings> fallbacks, RoutingStrategy strategy) {

        public Role {
            if (provider == null) {
                throw new IllegalArgumentException("A model role needs a provider: one of "
                        + List.of(ModelProvider.values()));
            }
            if (model == null || model.isBlank()) {
                throw new IllegalArgumentException("A model role needs a model name for provider " + provider);
            }
            effort = (effort == null || effort.isBlank()) ? null : effort.trim();
            fallbacks = (fallbacks != null) ? List.copyOf(fallbacks) : List.of();
            strategy = (strategy != null) ? strategy : RoutingStrategy.ORDERED;
        }

        public ModelSettings settings() {
            return new ModelSettings(this.provider, this.model, this.temperature, this.topP, this.topK, this.seed,
                    this.maxTokens, this.effort, this.numCtx, this.think, this.promptCache, this.promptCacheTtl);
        }
    }
}
