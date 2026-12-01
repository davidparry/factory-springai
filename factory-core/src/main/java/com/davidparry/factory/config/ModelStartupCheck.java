package com.davidparry.factory.config;

import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.RoutingStrategy;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;

/**
 * Checks the model settings against the model profiles once the context is up, so a limit no model
 * can honour or a budget nothing could count against fails startup instead of the first request,
 * and a routing setting that would do nothing says so. What the settings get wrong on their own,
 * {@link ModelsProperties} refuses as it is bound. Nothing here touches the network.
 */
final class ModelStartupCheck implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(ModelStartupCheck.class);

    private final ModelsProperties properties;

    private final ModelProfiles profiles;

    private final GuardedChatClientFactory factory;

    ModelStartupCheck(ModelsProperties properties, ModelProfiles profiles, GuardedChatClientFactory factory) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    public void afterSingletonsInstantiated() {
        CostBudget.requirePriced(this.properties.costBudgets(), this.profiles);
        AgentCostBudget.requirePriced(this.properties.agentCostBudgets(), this.profiles);
        for (ModelRole role : ModelRole.values()) {
            this.factory.resolve(role);
        }
        warnAboutIdleRouting();
    }

    private void warnAboutIdleRouting() {
        if (this.properties.routing().budgetAware() && this.properties.tokenBudgets().isEmpty()
                && this.properties.costBudgets().isEmpty()) {
            log.warn("factory.models.routing.budget-aware is on, but no factory.models.token-budgets or cost-budgets "
                    + "are set, so no model is ever near its budget");
        }
        this.properties.strategies().forEach((role, strategy) -> {
            if (strategy != RoutingStrategy.CHEAPEST) {
                return;
            }
            ModelsProperties.Role category = this.properties.forRole(role);
            Stream.concat(Stream.of(category.model()), category.fallbacks().stream().map(ModelSettings::model))
                    .filter(Objects::nonNull)
                    .filter(model -> this.profiles.find(model).filter(ModelProfile::priced).isEmpty())
                    .forEach(model -> log.warn(
                            "factory.models.{}.strategy is cheapest, but model '{}' has no prices, so it is tried after the priced ones; set input-usd-per-mtok and output-usd-per-mtok in models/profiles.yml",
                            role.name().toLowerCase(Locale.ROOT), model));
        });
    }
}
