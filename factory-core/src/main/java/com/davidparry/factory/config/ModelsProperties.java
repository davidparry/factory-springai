package com.davidparry.factory.config;

import java.time.Duration;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.ModelCatalog;
import com.davidparry.factory.adapter.llm.ModelPrices;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.PromptCache;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.domain.agent.ModelRole;

/**
 * {@code factory.models}: the model each role runs on and the fallbacks tried after it, overrides
 * for single agents, each priced model's prices, how long a failed model cools down, and the spend
 * budgets. Embabel calls the models; this says which.
 *
 * @param agents overrides for single agents, by agent id; an id with a dot needs the brackets
 * @param prices US dollars per million input and output tokens, by model
 * @param cooldown how long a model whose call failed is passed over
 */
@ConfigurationProperties("factory.models")
public record ModelsProperties(Role design, Role decision, Map<String, ModelSettings> agents,
        Map<String, ModelPrices> prices, Duration cooldown, Map<String, TokenBudget> tokenBudgets,
        Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentCostBudgets) {

    static final Duration COOLDOWN = Duration.ofMinutes(1);

    public ModelsProperties {
        agents = agents == null ? Map.of() : Map.copyOf(agents);
        prices = prices == null ? Map.of() : Map.copyOf(prices);
        cooldown = cooldown == null ? COOLDOWN : cooldown;
        tokenBudgets = tokenBudgets == null ? Map.of() : Map.copyOf(tokenBudgets);
        costBudgets = costBudgets == null ? Map.of() : Map.copyOf(costBudgets);
        Map<String, Map<String, AgentCostBudget>> shares = new HashMap<>();
        if (agentCostBudgets != null) {
            agentCostBudgets.forEach((agent, byModel) -> shares.put(agent, byModel == null ? Map.of() : Map.copyOf(byModel)));
        }
        agentCostBudgets = Map.copyOf(shares);
    }

    /** The roles and overrides as the catalog every call is resolved against. */
    public ModelCatalog catalog() {
        Map<ModelRole, ModelCatalog.Role> roles = new EnumMap<>(ModelRole.class);
        if (this.design != null) {
            roles.put(ModelRole.DESIGN, this.design.toRole("factory.models.design"));
        }
        if (this.decision != null) {
            roles.put(ModelRole.DECISION, this.decision.toRole("factory.models.decision"));
        }
        return new ModelCatalog(roles, this.agents);
    }

    /** Every model a dollar budget names, which needs its prices. */
    public TreeSet<String> budgeted() {
        TreeSet<String> models = new TreeSet<>(this.costBudgets.keySet());
        this.agentCostBudgets.values().forEach(byModel -> models.addAll(byModel.keySet()));
        return models;
    }

    /** One role's model, its call settings, and the fallbacks tried after it. */
    public record Role(ModelProvider provider, String model, Double temperature, Double topP, Integer topK,
            Integer seed, Integer maxTokens, String effort, Integer numCtx, Boolean think, PromptCache promptCache,
            String promptCacheTtl, Integer maxPromptTokens, List<ModelSettings> fallbacks) {

        ModelCatalog.Role toRole(String where) {
            ModelSettings primary = new ModelSettings(this.provider, this.model, this.temperature, this.topP,
                    this.topK, this.seed, this.maxTokens, this.effort, this.numCtx, this.think, this.promptCache,
                    this.promptCacheTtl, this.maxPromptTokens).requireComplete(where);
            List<ModelSettings> chain = this.fallbacks == null ? List.of() : this.fallbacks;
            for (int i = 0; i < chain.size(); i++) {
                chain.get(i).requireComplete("%s.fallbacks[%d]".formatted(where, i));
            }
            return new ModelCatalog.Role(primary, chain);
        }
    }
}
