package com.davidparry.factory.adapter.llm;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.TreeSet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.metadata.RateLimit;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.model.PromptUsage;

/**
 * Decides which of an agent's models takes the next call, and learns from how each call went.
 *
 * <p>Models are tried in the order their category's {@link RoutingStrategy} gives: as configured,
 * cheapest first, or the smallest window that holds the request first. One that is cooling down
 * after a failure moves to the back, so another model answers while it recovers and a model with no
 * alternative is still tried. With {@link RoutingSettings#budgetAware()}, one that has spent its
 * soft limit of a budget moves back too, ahead of the cooling ones. One the limits check disabled,
 * one that missed a golden case of the canary, one its provider says is missing, one on a provider
 * whose spend limit is reached, and one a call would take over a token or cost budget, the agent's
 * included, are skipped without a call.
 *
 * <p>Only failures another model could avoid cool a model down: the provider down or rate-limiting,
 * a rejected key, a missing model, a spend limit. A call a cost budget stopped partway moves on to the
 * next model without cooling this one. Everything else, a bad answer included, stays with the step's
 * own retry policy.
 */
public final class ModelRouter {

    private static final Logger log = LoggerFactory.getLogger(ModelRouter.class);

    /** Failures that send the call to the next model. */
    static final Set<ReasonCode> FALLBACK_REASONS = EnumSet.of(ReasonCode.RATE_LIMITED,
            ReasonCode.PROVIDER_UNAVAILABLE, ReasonCode.PROVIDER_UNREACHABLE, ReasonCode.TIMEOUT, ReasonCode.IO,
            ReasonCode.UNAUTHORIZED, ReasonCode.NOT_FOUND, ReasonCode.SPEND_LIMIT, ReasonCode.COST_BUDGET);

    /** Why a model was passed over without a call; {@code cause} is the refusal to rethrow when nothing else can answer. */
    public record Skip(ReasonCode reason, RuntimeException cause) {

        public Skip {
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * What each model may spend, in tokens and in US dollars, keyed by model id, and what one agent may
     * spend on one model in US dollars, keyed by agent id and then model id.
     */
    public record Budgets(Map<String, TokenBudget> tokens, Map<String, CostBudget> dollars,
            Map<String, Map<String, AgentCostBudget>> agentDollars) {

        public Budgets {
            tokens = tokens == null ? Map.of() : Map.copyOf(tokens);
            dollars = dollars == null ? Map.of() : Map.copyOf(dollars);
            agentDollars = agentDollars == null ? Map.of() : Map.copyOf(agentDollars);
        }

        public Budgets(Map<String, TokenBudget> tokens, Map<String, CostBudget> dollars) {
            this(tokens, dollars, Map.of());
        }

        public static Budgets none() {
            return new Budgets(Map.of(), Map.of(), Map.of());
        }
    }

    /**
     * One limit on a model, or on one agent's calls on it, with what was spent in its {@code window}:
     * tokens, or micro-dollars. {@code holder} names whose spend it limits.
     */
    record Limit(String holder, SpendWindow window, long spent, long most, boolean dollars) {
    }

    private final ModelHealth health;

    private final TokenLedger ledger;

    private final Budgets budgets;

    private final RoutingSettings settings;

    private final Map<ModelRole, RoutingStrategy> strategies;

    private final ModelGate gate;

    private final FailureClassifier classifier;

    private final Clock clock;

    private final boolean dropsSkipped;

    public ModelRouter(ModelHealth health, TokenLedger ledger, Budgets budgets, RoutingSettings settings,
            Map<ModelRole, RoutingStrategy> strategies, ModelGate gate, FailureClassifier classifier, Clock clock) {
        this(health, ledger, budgets, settings, strategies, gate, classifier, clock, true);
    }

    private ModelRouter(ModelHealth health, TokenLedger ledger, Budgets budgets, RoutingSettings settings,
            Map<ModelRole, RoutingStrategy> strategies, ModelGate gate, FailureClassifier classifier, Clock clock,
            boolean dropsSkipped) {
        this.health = Objects.requireNonNull(health, "health");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.budgets = Objects.requireNonNull(budgets, "budgets");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.strategies = Map.copyOf(strategies);
        this.gate = Objects.requireNonNull(gate, "gate");
        this.classifier = Objects.requireNonNull(classifier, "classifier");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.dropsSkipped = dropsSkipped;
    }

    /**
     * This router for the canary's own checks: the same health, budgets and gate, except that a model
     * the canary took out of routing still takes a call, so a later check can pass it again.
     */
    public ModelRouter forCanary() {
        return new ModelRouter(this.health, this.ledger, this.budgets, this.settings, this.strategies, this.gate,
                this.classifier, this.clock, false);
    }

    /** How {@code role}'s models are ordered; as configured unless its category says otherwise. */
    public RoutingStrategy strategy(ModelRole role) {
        return this.strategies.getOrDefault(role, RoutingStrategy.ORDERED);
    }

    /**
     * {@code chain}, one agent's models, in the order to try them now: those cooling down last and,
     * with budget-aware routing, those near a budget just before them. {@code role}'s strategy orders
     * each part, except the cooling models, which keep the configured order.
     */
    public List<CallEstimate> order(ModelRole role, List<CallEstimate> chain) {
        List<CallEstimate> ready = new ArrayList<>();
        List<CallEstimate> near = new ArrayList<>();
        List<CallEstimate> cooling = new ArrayList<>();
        for (CallEstimate estimate : chain) {
            if (coolingReason(estimate.model()).isPresent()) {
                cooling.add(estimate);
            }
            else {
                (nearBudget(estimate.model()) ? near : ready).add(estimate);
            }
        }
        RoutingStrategy strategy = strategy(role);
        List<CallEstimate> ordered = new ArrayList<>(strategy.order(ready));
        ordered.addAll(strategy.order(near));
        ordered.addAll(cooling);
        return List.copyOf(ordered);
    }

    /**
     * Whether budget-aware routing is on and {@code model} has spent the soft limit of any of its
     * token or cost budgets, over the rolling window that budget counts.
     */
    public boolean nearBudget(ResolvedModel model) {
        return this.settings.budgetAware() && limits(model).stream()
                .anyMatch(limit -> limit.spent() >= this.settings.softLimit() * limit.most());
    }

    /**
     * Why the model is cooling down, when it is: the failure code that started the cooldown. A
     * missing model and a spent account are not cooling; {@link #unusable} skips them.
     */
    public Optional<String> coolingReason(ResolvedModel model) {
        return this.health.cooling(model).map(ModelHealth.Cooling::reason)
                .filter(reason -> !ReasonCode.NOT_FOUND.code().equals(reason)
                        && !ReasonCode.SPEND_LIMIT.code().equals(reason));
    }

    /**
     * Why {@code model} cannot take any call now: {@link ReasonCode#DISABLED} by the limits check,
     * {@link ReasonCode#DRIFTED} by the canary, except on the router {@link #forCanary()} gives,
     * {@link ReasonCode#MISSING} at its provider, or its provider at its spend limit
     * ({@link ReasonCode#BUDGET}). Empty when it can, which is asked before the prompt is planned for it.
     */
    public Optional<Skip> unusable(ResolvedModel model) {
        try {
            this.gate.requireUsable(model);
        }
        catch (ModelLimitsException disabled) {
            return Optional.of(new Skip(ReasonCode.DISABLED, disabled));
        }
        if (this.dropsSkipped && this.health.dropped(model).isPresent()) {
            return Optional.of(new Skip(ReasonCode.DRIFTED, null));
        }
        return switch (this.health.cooling(model).map(ModelHealth.Cooling::reason).flatMap(ReasonCode::of)
                .orElse(null)) {
            case NOT_FOUND -> Optional.of(new Skip(ReasonCode.MISSING, null));
            case SPEND_LIMIT -> Optional.of(new Skip(ReasonCode.BUDGET, null));
            case null, default -> Optional.empty();
        };
    }

    /**
     * Whether a call of {@code agent} with about {@code promptTokens} and a reply of up to
     * {@code outputTokens} would overrun one of the model's token or cost budgets for the rolling
     * minute, day or month, the agent's cost budget on the model, its per-call limit included, or the
     * headroom the provider last reported. The cost assumes the whole reply is used and, on a model
     * that caches, the whole prompt written to the cache.
     */
    public boolean overBudget(AgentId agent, ResolvedModel model, long promptTokens, long outputTokens) {
        long tokens = promptTokens + outputTokens;
        long costMicros = model.worstCostMicros(promptTokens, outputTokens);
        AgentCostBudget budget = agentBudget(agent, model);
        if (budget != null && budget.perCallMicros() != null && costMicros > budget.perCallMicros()) {
            return true;
        }
        for (Limit limit : windows(agent, model)) {
            if (limit.spent() + (limit.dollars() ? costMicros : tokens) > limit.most()) {
                return true;
            }
        }
        OptionalLong headroom = this.health.headroom(model);
        return headroom.isPresent() && tokens > headroom.getAsLong();
    }

    /**
     * Records what a call of {@code agent} on {@code model} spent, whether it answered or not, and
     * returns its cost in micro-dollars at the model's prices: 0 when it has none.
     */
    public long spent(AgentId agent, ResolvedModel model, PromptUsage prompt, long completionTokens) {
        long costMicros = model.profile().costMicros(prompt, completionTokens);
        this.ledger.record(agent, model.model(), prompt.total() + completionTokens, costMicros, this.clock.instant());
        return costMicros;
    }

    /**
     * The dollar limits one call of {@code agent} on {@code model} checks before each request it
     * sends: the agent's per-call limit, and the cost budgets of the model and of the agent on it,
     * read from the ledger at each check.
     */
    public CostGuard costGuard(AgentId agent, ResolvedModel model) {
        AgentCostBudget budget = agentBudget(agent, model);
        return new CostGuard(agent, model, budget == null ? null : budget.perCallMicros(),
                () -> windows(agent, model).stream().filter(Limit::dollars).toList());
    }

    /** The model's limits and {@code agent}'s on it. */
    private List<Limit> windows(AgentId agent, ResolvedModel model) {
        List<Limit> windows = new ArrayList<>(limits(model));
        windows.addAll(agentLimits(agent, model));
        return windows;
    }

    /** Every limit set for {@code model}, each with what the model spent in its window. */
    private List<Limit> limits(ResolvedModel model) {
        TokenBudget tokens = this.budgets.tokens().get(model.model());
        CostBudget dollars = this.budgets.dollars().get(model.model());
        if (tokens == null && dollars == null) {
            return List.of();
        }
        String holder = "'%s'".formatted(model.model());
        Instant now = this.clock.instant();
        List<Limit> limits = new ArrayList<>();
        for (SpendWindow window : SpendWindow.values()) {
            Long tokenLimit = tokens == null ? null : tokens.limit(window);
            Long costLimit = dollars == null ? null : dollars.limitMicros(window);
            if (tokenLimit == null && costLimit == null) {
                continue;
            }
            TokenLedger.Spend spent = this.ledger.spentSince(model.model(), now.minus(window.length()));
            if (tokenLimit != null) {
                limits.add(new Limit(holder, window, spent.tokens(), tokenLimit, false));
            }
            if (costLimit != null) {
                limits.add(new Limit(holder, window, spent.costMicros(), costLimit, true));
            }
        }
        return limits;
    }

    /** Every window limit set for {@code agent} on {@code model}, each with what the agent spent on it. */
    private List<Limit> agentLimits(AgentId agent, ResolvedModel model) {
        AgentCostBudget budget = agentBudget(agent, model);
        if (budget == null) {
            return List.of();
        }
        String holder = "%s on '%s'".formatted(agent, model.model());
        Instant now = this.clock.instant();
        List<Limit> limits = new ArrayList<>();
        for (SpendWindow window : SpendWindow.values()) {
            Long costLimit = budget.limitMicros(window);
            if (costLimit != null) {
                long spent = this.ledger.spentSince(agent, model.model(), now.minus(window.length())).costMicros();
                limits.add(new Limit(holder, window, spent, costLimit, true));
            }
        }
        return limits;
    }

    private AgentCostBudget agentBudget(AgentId agent, ResolvedModel model) {
        return this.budgets.agentDollars().getOrDefault(agent.value(), Map.of()).get(model.model());
    }

    /**
     * Fails when {@code factory.models.agent-cost-budgets} names an agent that is not in {@code agents},
     * the ones the packs define, because a misspelt id would limit nothing.
     */
    public void requireKnownAgents(Collection<AgentId> agents) {
        Set<String> known = new TreeSet<>();
        agents.forEach(agent -> known.add(agent.value()));
        List<String> unknown = this.budgets.agentDollars().keySet().stream().filter(agent -> !known.contains(agent))
                .sorted().toList();
        if (!unknown.isEmpty()) {
            throw new IllegalStateException(
                    "factory.models.agent-cost-budgets names %s, but no agent pack has that id; agents are %s"
                            .formatted(unknown, known));
        }
    }

    /**
     * Fails when {@code agent}'s cost budgets name a model outside {@code models}, the ones it runs on,
     * because that budget would limit nothing. A model missing from {@code factory.models.allowed} is
     * never among them.
     */
    public void requireRunsOn(AgentId agent, List<ResolvedModel> models) {
        List<String> runsOn = models.stream().map(ResolvedModel::model).toList();
        List<String> stray = this.budgets.agentDollars().getOrDefault(agent.value(), Map.of()).keySet().stream()
                .filter(model -> !runsOn.contains(model)).sorted().toList();
        if (!stray.isEmpty()) {
            throw new IllegalStateException("factory.models.agent-cost-budgets.[%s] names %s, but the agent runs only on %s"
                    .formatted(agent, stray, runsOn));
        }
    }

    /**
     * Fails when one request of {@code agent} on {@code model} may already cost more than the agent's
     * per-call limit there, its fixed prompt of {@code fixedPromptTokens} with the whole reserved reply,
     * because no call on that model could then answer.
     */
    public void requireAffordable(AgentId agent, ResolvedModel model, long fixedPromptTokens) {
        AgentCostBudget budget = agentBudget(agent, model);
        Long perCall = budget == null ? null : budget.perCallMicros();
        long oneRequest = model.worstCostMicros(fixedPromptTokens, model.maxTokens());
        if (perCall != null && oneRequest > perCall) {
            throw new IllegalStateException(("factory.models.agent-cost-budgets.[%s].[%s].per-call is %s, but one request"
                    + " may cost %s: the agent's fixed prompt of about %d tokens and a reply of up to %d")
                    .formatted(agent, model.model(), CostGuard.usd(perCall), CostGuard.usd(oneRequest),
                            fixedPromptTokens, model.maxTokens()));
        }
    }

    /**
     * Keeps the token headroom the provider reported after a call that answered, until the reset it
     * gave; nothing is kept when the report lacks a token limit, a remaining count or a reset.
     */
    public void served(ResolvedModel model, RateLimit rateLimit) {
        if (rateLimit == null || rateLimit.getTokensLimit() == null || rateLimit.getTokensLimit() <= 0
                || rateLimit.getTokensRemaining() == null) {
            return;
        }
        Duration reset = rateLimit.getTokensReset();
        if (reset != null && reset.isPositive()) {
            this.health.headroom(model, rateLimit.getTokensRemaining(), reset);
        }
    }

    /** Whether another model could avoid {@code failure}, so the call moves on to the next model. */
    public static boolean fallsBack(StepFailure failure) {
        return FALLBACK_REASONS.stream().anyMatch(failure::is);
    }

    /**
     * Classifies a failed call and, when another model could avoid the failure ({@link #fallsBack}),
     * cools this model, or its whole provider, down, unless a cost budget stopped the call. Any other
     * failure is the step's to handle.
     */
    public StepFailure failed(ResolvedModel model, Throwable error) {
        StepFailure failure = this.classifier.classify(error);
        if (!fallsBack(failure)) {
            return failure;
        }
        String provider = model.provider().name().toLowerCase(Locale.ROOT);
        switch (ReasonCode.of(failure.reason()).orElseThrow()) {
            case UNAUTHORIZED -> {
                if (this.health.coolDown(model.provider(), this.settings.unauthorizedCooldown(), failure.reason())) {
                    log.error("{} rejected the API key ({}); its models are skipped for {}", provider, failure.detail(),
                            this.settings.unauthorizedCooldown());
                }
            }
            case SPEND_LIMIT -> {
                if (this.health.coolDown(model.provider(), this.settings.unauthorizedCooldown(), failure.reason())) {
                    log.error("{} reports the account's spend limit is reached ({}); its models are skipped for {}",
                            provider, failure.detail(), this.settings.unauthorizedCooldown());
                }
            }
            case NOT_FOUND -> {
                this.health.coolDown(model, this.settings.unauthorizedCooldown(), failure.reason());
                log.warn("Model '{}' is missing at {} ({}); it is skipped for {}", model.model(), provider,
                        failure.detail(), this.settings.unauthorizedCooldown());
            }
            case RATE_LIMITED -> this.health.coolDown(model, rateLimitCooldown(error), failure.reason());
            case COST_BUDGET -> {
                // The model is healthy, and the ledger keeps calls off it while a window limit is spent.
            }
            default -> this.health.coolDown(model, this.settings.cooldown(), failure.reason());
        }
        return failure;
    }

    /** Until the provider's {@code retry-after} or reset time, capped; the plain cooldown when it gives neither. */
    private Duration rateLimitCooldown(Throwable error) {
        return this.classifier.retryAfter(error)
                .map(wait -> wait.compareTo(this.settings.maxRetryAfter()) > 0 ? this.settings.maxRetryAfter() : wait)
                .orElse(this.settings.cooldown());
    }
}
