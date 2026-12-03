package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;

import com.embabel.common.ai.model.ModelSelectionContext;
import com.embabel.common.ai.model.RoleResolution;
import com.embabel.common.ai.model.RoleResolver;

import com.davidparry.factory.domain.agent.ModelRole;

/**
 * What a role means for one call: the first of its candidates that is neither on cooldown nor over
 * a spend budget. A role is an agent's id, which gets the agent's candidates, or a model role's
 * name. Embabel asks on every call, so when a call fails and its action retries, the retry reaches
 * the next model. With every candidate passed over, the first still within its budgets is tried
 * anyway, and its failure is the step's. With every candidate over a budget, the role gets its
 * first, and {@link SpendGuardRail} refuses the call.
 */
public final class FactoryRoleResolver implements RoleResolver, Ordered {

    private static final Logger log = LoggerFactory.getLogger(FactoryRoleResolver.class);

    private final ModelCatalog catalog;

    private final Map<String, ModelRole> agents;

    private final ModelServices services;

    private final ModelCooldowns cooldowns;

    private final SpendLedger spend;

    /** @param agents each agent's model role, by agent id */
    public FactoryRoleResolver(ModelCatalog catalog, Map<String, ModelRole> agents, ModelServices services,
            ModelCooldowns cooldowns, SpendLedger spend) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.agents = Map.copyOf(agents);
        this.services = Objects.requireNonNull(services, "services");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.spend = Objects.requireNonNull(spend, "spend");
        catalog.overriddenAgents().stream().sorted().filter(agent -> !this.agents.containsKey(agent)).findFirst()
                .ifPresent(agent -> {
                    throw new IllegalStateException("factory.models.agents names '%s', which no pack defines; the agents are %s"
                            .formatted(agent, this.agents.keySet().stream().sorted().toList()));
                });
    }

    @Override
    public RoleResolution resolve(String role, ModelSelectionContext context) {
        Optional<Choice> choice = choose(role);
        return choice.map(chosen -> (RoleResolution) new RoleResolution.Service(this.services.service(chosen.settings()),
                this.services.options(chosen.settings(), chosen.role()))).orElse(null);
    }

    /** The model {@code role} would get now, or empty when it is not a role this resolver knows. */
    public Optional<Choice> choose(String role) {
        return pick(role, true);
    }

    /**
     * The model {@code role} would get now, or empty when every one of its candidates is cooling down
     * or over a budget, or it is not a role this resolver knows.
     */
    public Optional<Choice> available(String role) {
        return pick(role, false);
    }

    /**
     * The budget the model {@code role} would get now has used up, which a role meets only once
     * every one of its candidates has used one up.
     */
    public Optional<Spent> overBudget(String role) {
        String agent = this.agents.containsKey(role) ? role : null;
        return choose(role).flatMap(choice -> this.spend.spent(agent, choice.settings().model())
                .map(budget -> new Spent(choice.settings().model(), budget)));
    }

    private Optional<Choice> pick(String role, boolean orFirst) {
        ModelRole modelRole = this.agents.get(role);
        String agent = modelRole == null ? null : role;
        if (modelRole == null) {
            modelRole = roleNamed(role);
            if (modelRole == null) {
                return Optional.empty();
            }
        }
        List<ModelSettings> candidates = this.catalog.candidates(agent, modelRole);
        ModelSettings cooling = null;
        for (ModelSettings candidate : candidates) {
            Optional<String> spent = this.spend.spent(agent, candidate.model());
            if (spent.isPresent()) {
                log.info("Role {} passes over {}: {} used up", role, candidate.model(), spent.get());
                continue;
            }
            if (this.cooldowns.cooling(candidate.model())) {
                log.debug("Role {} passes over {}: cooling down", role, candidate.model());
                cooling = cooling == null ? candidate : cooling;
                continue;
            }
            return Optional.of(new Choice(candidate, modelRole));
        }
        if (!orFirst) {
            return Optional.empty();
        }
        return Optional.of(new Choice(cooling != null ? cooling : candidates.getFirst(), modelRole));
    }

    private static ModelRole roleNamed(String role) {
        for (ModelRole candidate : ModelRole.values()) {
            if (candidate.name().equalsIgnoreCase(role)) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }

    /** The model a role resolved to, and the model role it runs under. */
    public record Choice(ModelSettings settings, ModelRole role) {
    }

    /** A model a role resolved to, and the budget it has used up: {@code token-budget} or {@code cost-budget}. */
    public record Spent(String model, String budget) {
    }
}
