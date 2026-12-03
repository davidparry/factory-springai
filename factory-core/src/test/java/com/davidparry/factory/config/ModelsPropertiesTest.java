package com.davidparry.factory.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.ModelCatalog;
import com.davidparry.factory.adapter.llm.ModelPrices;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ModelsPropertiesTest {

    private static final Map<String, Object> ROLES = Map.of("factory.models.design.provider", "anthropic",
            "factory.models.design.model", "claude-sonnet-5-5", "factory.models.decision.provider", "ollama",
            "factory.models.decision.model", "qwen3:4b-thinking-2507-q4_K_M");

    @Test
    void bindsRolesFallbacksAgentsPricesAndBudgetsByTheirBracketedIds() {
        Map<String, Object> yaml = new LinkedHashMap<>(ROLES);
        yaml.put("factory.models.design.max-tokens", "16000");
        yaml.put("factory.models.design.effort", "high");
        yaml.put("factory.models.design.prompt-cache", "system");
        yaml.put("factory.models.design.fallbacks[0].provider", "ollama");
        yaml.put("factory.models.design.fallbacks[0].model", "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        yaml.put("factory.models.design.fallbacks[0].max-tokens", "4096");
        yaml.put("factory.models.agents.[design.components].top-p", "0.9");
        yaml.put("factory.models.agents.[design.components].num-ctx", "8192");
        yaml.put("factory.models.agents.[design.components].think", "false");
        yaml.put("factory.models.prices.[claude-sonnet-5-5].input", "2.5");
        yaml.put("factory.models.prices.[claude-sonnet-5-5].output", "12.50");
        yaml.put("factory.models.token-budgets.[claude-sonnet-5-5].per-minute", "400000");
        yaml.put("factory.models.cost-budgets.[claude-sonnet-5-5].per-day", "25");
        yaml.put("factory.models.agent-cost-budgets.[design.components].[claude-opus-5-5].per-day", "15");
        yaml.put("factory.models.cooldown", "30s");

        ModelsProperties bound = bind(yaml);

        ModelCatalog catalog = bound.catalog();
        assertThat(catalog.role(ModelRole.DESIGN).primary()).satisfies(design -> {
            assertThat(design.maxTokens()).isEqualTo(16000);
            assertThat(design.effort()).isEqualTo("high");
        });
        assertThat(catalog.role(ModelRole.DESIGN).fallbacks()).singleElement().satisfies(fallback -> {
            assertThat(fallback.provider()).isEqualTo(ModelProvider.OLLAMA);
            assertThat(fallback.maxTokens()).isEqualTo(4096);
        });
        assertThat(catalog.overriddenAgents()).containsExactly("design.components");
        ModelSettings components = bound.agents().get("design.components");
        assertThat(components.topP()).isEqualTo(0.9);
        assertThat(components.numCtx()).isEqualTo(8192);
        assertThat(components.think()).isFalse();
        assertThat(bound.prices()).containsEntry("claude-sonnet-5-5",
                new ModelPrices(new BigDecimal("2.5"), new BigDecimal("12.50")));
        assertThat(bound.tokenBudgets()).containsEntry("claude-sonnet-5-5", new TokenBudget(400_000L, null, null));
        assertThat(bound.costBudgets()).containsEntry("claude-sonnet-5-5",
                new CostBudget(null, new BigDecimal("25"), null));
        assertThat(bound.agentCostBudgets().get("design.components")).containsOnly(Map.entry("claude-opus-5-5",
                new AgentCostBudget(null, new BigDecimal("15"), null)));
        assertThat(bound.budgeted()).containsExactly("claude-opus-5-5", "claude-sonnet-5-5");
        assertThat(bound.cooldown()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void nothingButTheRolesMeansNoOverridesPricesOrBudgetsAndAMinuteCooldown() {
        ModelsProperties bound = bind(ROLES);

        assertThat(bound.agents()).isEmpty();
        assertThat(bound.prices()).isEmpty();
        assertThat(bound.tokenBudgets()).isEmpty();
        assertThat(bound.costBudgets()).isEmpty();
        assertThat(bound.agentCostBudgets()).isEmpty();
        assertThat(bound.budgeted()).isEmpty();
        assertThat(bound.cooldown()).isEqualTo(Duration.ofMinutes(1));
        assertThat(bound.catalog().role(ModelRole.DECISION).primary())
                .isEqualTo(ModelSettings.of(ModelProvider.OLLAMA, "qwen3:4b-thinking-2507-q4_K_M"));
    }

    @Test
    void bindsAJudgeRunInsideTheJvmByItsMarkerCoordinate() {
        String coordinate = "org.modeljars.huggingface:unsloth.qwen3.5-4b-gguf.q4_k_m:3.5.0-q4_k_m.2";
        Map<String, Object> yaml = new LinkedHashMap<>(ROLES);
        yaml.put("factory.models.decision.provider", "modeljars");
        yaml.put("factory.models.decision.model", coordinate);
        yaml.put("factory.models.decision.num-ctx", "16384");

        ModelSettings judge = bind(yaml).catalog().role(ModelRole.DECISION).primary();

        assertThat(judge.provider()).isEqualTo(ModelProvider.MODELJARS);
        assertThat(judge.model()).isEqualTo(coordinate);
        assertThat(judge.numCtx()).isEqualTo(16384);
    }

    @Test
    void aRoleOrAFallbackWithoutAProviderAndAModelIsRefusedByItsKey() {
        Map<String, Object> noModel = new LinkedHashMap<>(ROLES);
        noModel.remove("factory.models.design.model");
        Map<String, Object> badFallback = new LinkedHashMap<>(ROLES);
        badFallback.put("factory.models.design.fallbacks[0].provider", "ollama");

        assertThatIllegalStateException().isThrownBy(() -> bind(noModel).catalog())
                .withMessage("factory.models.design needs both a provider and a model");
        assertThatIllegalStateException().isThrownBy(() -> bind(badFallback).catalog())
                .withMessage("factory.models.design.fallbacks[0] needs both a provider and a model");
    }

    @Test
    void aMissingRoleIsNamedWhenTheCatalogIsBuilt() {
        Map<String, Object> designOnly = new LinkedHashMap<>(ROLES);
        designOnly.remove("factory.models.decision.provider");
        designOnly.remove("factory.models.decision.model");

        assertThatIllegalStateException().isThrownBy(() -> bind(designOnly).catalog())
                .withMessage("No model configured for role DECISION; set factory.models.decision");
    }

    @Test
    void anEmptyValueClearsTheFallbacksALowerSourceConfigured() {
        Map<String, Object> base = new LinkedHashMap<>(ROLES);
        base.put("factory.models.design.fallbacks[0].provider", "ollama");
        base.put("factory.models.design.fallbacks[0].model", "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

        ModelsProperties cleared = new Binder(
                new MapConfigurationPropertySource(Map.of("factory.models.design.fallbacks", "")),
                new MapConfigurationPropertySource(base)).bind("factory.models", ModelsProperties.class).get();

        assertThat(bind(base).catalog().role(ModelRole.DESIGN).fallbacks()).hasSize(1);
        assertThat(cleared.catalog().role(ModelRole.DESIGN).fallbacks()).as("how the live tests pin one model")
                .isEmpty();
    }

    @Test
    void refusesBudgetsAndPricesBelowZero() {
        assertThatIllegalArgumentException().isThrownBy(() -> new TokenBudget(0L, null, null))
                .withMessageContaining("positive limits");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AgentCostBudget(BigDecimal.ZERO, null, BigDecimal.ONE))
                .withMessageContaining("positive limits in US dollars, not 0 per minute");
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentCostBudget(null, null, null))
                .withMessageContaining("at least one of per-minute, per-day and per-month");
        assertThatIllegalArgumentException().isThrownBy(() -> new ModelPrices(BigDecimal.ONE, new BigDecimal("-1")))
                .withMessage("A model's prices cannot be negative");
    }

    private static ModelsProperties bind(Map<String, Object> yaml) {
        return new Binder(new MapConfigurationPropertySource(yaml)).bind("factory.models", ModelsProperties.class)
                .get();
    }
}
