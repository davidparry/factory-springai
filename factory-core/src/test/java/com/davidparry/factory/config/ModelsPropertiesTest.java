package com.davidparry.factory.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.ModelProfileOverride;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.llm.RoutingStrategy;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.testsupport.Models;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelsPropertiesTest {

    private static final ModelsProperties.Role CLAUDE =
            role(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", 16000, "medium", null);

    private static final ModelsProperties.Role LOCAL_JUDGE =
            role(ModelProvider.OLLAMA, "qwen3:4b-thinking-2507-q4_K_M", 1024, null, 16384);

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(BindsModels.class)
            .withPropertyValues("factory.models.design.provider=anthropic",
                    "factory.models.design.model=claude-sonnet-5-5", "factory.models.decision.provider=ollama",
                    "factory.models.decision.model=qwen3:4b-thinking-2507-q4_K_M");

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(ModelsProperties.class)
    static class BindsModels {
    }

    @Test
    void resolvesTheModelConfiguredForEachStep() {
        ModelsProperties properties = properties(List.of(), CLAUDE, LOCAL_JUDGE);

        assertThat(properties.forRole(ModelRole.DESIGN).provider()).isEqualTo(ModelProvider.ANTHROPIC);
        assertThat(properties.forRole(ModelRole.REVIEW).provider()).as("unset review uses the design model")
                .isEqualTo(ModelProvider.ANTHROPIC);
        assertThat(properties.forRole(ModelRole.DECISION).provider()).isEqualTo(ModelProvider.OLLAMA);
        assertThat(properties.category(ModelRole.DECISION).settings().model())
                .isEqualTo("qwen3:4b-thinking-2507-q4_K_M");
    }

    @Test
    void passesEffortAndThePinnedWindowThroughToTheCategoryLayer() {
        ModelsProperties properties = properties(List.of(), CLAUDE, LOCAL_JUDGE);

        ModelSettings design = properties.category(ModelRole.DESIGN).settings();
        ModelSettings judge = properties.category(ModelRole.DECISION).settings();

        assertThat(design.effort()).isEqualTo("medium");
        assertThat(design.maxTokens()).isEqualTo(16000);
        assertThat(judge.numCtx()).isEqualTo(16384);
        assertThat(judge.effort()).isNull();
        assertThat(properties.category(ModelRole.DESIGN).key("max-tokens")).isEqualTo("factory.models.design.max-tokens");
    }

    @Test
    void aBlankEffortMeansNoneSoAProviderSwitchCanClearIt() {
        ModelsProperties.Role role = role(ModelProvider.OLLAMA, "qwen3:4b-thinking-2507-q4_K_M", null, " ", null);

        assertThat(role.effort()).isNull();
    }

    @Test
    void keepsProfileOverridesAndDefaultsThemToNone() {
        ModelProfileOverride bigger = new ModelProfileOverride(null, null, 65536, null, null, null, null, null, null,
                null, null, null, null, null, null, null);

        assertThat(new ModelsProperties(List.of(), CLAUDE, LOCAL_JUDGE, Map.of("qwen3:4b-thinking-2507-q4_K_M", bigger),
                null, null, null, null, null, null, null)
                .profiles()).containsEntry("qwen3:4b-thinking-2507-q4_K_M", bigger);
        assertThat(properties(List.of(), CLAUDE, LOCAL_JUDGE).profiles()).isEmpty();
    }

    @Test
    void refusesToStartWhenAStepHasNoModel() {
        ModelsProperties properties = properties(List.of(), CLAUDE, null);

        assertThatIllegalStateException().isThrownBy(() -> properties.forRole(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision");
    }

    @Test
    void limitsAreVerifiedAndRecheckedEveryMinuteUnlessConfiguredOtherwise() {
        assertThat(properties(List.of(), CLAUDE, LOCAL_JUDGE)).satisfies(defaults -> {
            assertThat(defaults.verifyLimits()).isTrue();
            assertThat(defaults.verifyLimitsRecheck()).isEqualTo(Duration.ofMinutes(1));
        });

        this.contexts.withPropertyValues("factory.models.verify-limits=false",
                "factory.models.verify-limits-recheck=5m").run(context -> {
                    ModelsProperties bound = context.getBean(ModelsProperties.class);
                    assertThat(bound.verifyLimits()).isFalse();
                    assertThat(bound.verifyLimitsRecheck()).isEqualTo(Duration.ofMinutes(5));
                });
    }

    @Test
    void bootRefusesAMissingCategoryOrARecheckThatIsNotPositiveAsItBindsThem() {
        new ApplicationContextRunner().withUserConfiguration(BindsModels.class)
                .withPropertyValues("factory.models.design.provider=anthropic",
                        "factory.models.design.model=claude-sonnet-5-5")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class).rootCause()
                        .hasMessageContaining("No model configured for role DECISION; set factory.models.decision")
                        .hasMessageNotContaining("role DESIGN"));
        new ApplicationContextRunner().withUserConfiguration(BindsModels.class)
                .withPropertyValues("factory.models.decision.provider=ollama",
                        "factory.models.decision.model=qwen3:8b-q4_K_M")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class).rootCause()
                        .hasMessageContaining("No model configured for role DESIGN; set factory.models.design")
                        .hasMessageNotContaining("role DECISION"));

        this.contexts.withPropertyValues("factory.models.verify-limits-recheck=0s")
                .run(context -> assertThat(context).hasFailed().getFailure()
                        .hasRootCauseInstanceOf(BindValidationException.class).rootCause()
                        .hasMessageContaining("factory.models.verify-limits-recheck needs a positive duration, not PT0S"));
    }

    @Test
    void rejectsAModelOutsideTheAllowList() {
        ModelsProperties properties = properties(List.of("qwen3:4b-thinking-2507-q4_K_M"), CLAUDE, LOCAL_JUDGE);

        assertThatIllegalStateException().isThrownBy(() -> properties.requireAllowed("claude-opus-5-5"))
                .withMessageContaining("claude-opus-5-5")
                .withMessageContaining("factory.models.allowed");
        assertThatCode(() -> properties.requireAllowed("qwen3:4b-thinking-2507-q4_K_M")).doesNotThrowAnyException();
    }

    @Test
    void anEmptyAllowListAllowsAnything() {
        ModelsProperties properties = properties(null, CLAUDE, LOCAL_JUDGE);

        assertThat(properties.allowed()).isEmpty();
        assertThatCode(() -> properties.requireAllowed("anything-at-all")).doesNotThrowAnyException();
    }

    @Test
    void aRoleWithoutAProviderOrModelIsRejectedAtBindingTime() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> role(null, "claude-sonnet-5-5", null, null, null))
                .withMessageContaining("provider");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> role(ModelProvider.OLLAMA, " ", null, null, null))
                .withMessageContaining("model name");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> role(ModelProvider.OLLAMA, null, null, null, null))
                .withMessageContaining("model name");
    }

    @Test
    void routingDefaultsAndNoBudgetsWhenNothingIsConfigured() {
        ModelsProperties properties = properties(List.of(), CLAUDE, LOCAL_JUDGE);

        assertThat(properties.routing()).isEqualTo(RoutingSettings.defaults());
        assertThat(properties.routing().cooldown()).isEqualTo(Duration.ofSeconds(60));
        assertThat(properties.routing().unauthorizedCooldown()).isEqualTo(Duration.ofMinutes(30));
        assertThat(properties.routing().budgetAware()).as("budget-aware routing is switched on, not assumed")
                .isFalse();
        assertThat(properties.routing().softLimit()).isEqualTo(0.8);
        assertThat(properties.tokenBudgets()).isEmpty();
        assertThat(properties.costBudgets()).isEmpty();
        assertThat(properties.agentCostBudgets()).isEmpty();
        assertThat(properties.strategies()).as("as configured unless a category says otherwise")
                .containsEntry(ModelRole.DESIGN, RoutingStrategy.ORDERED)
                .containsEntry(ModelRole.REVIEW, RoutingStrategy.ORDERED)
                .containsEntry(ModelRole.DECISION, RoutingStrategy.ORDERED);
        assertThat(properties.agents()).isEmpty();
        assertThat(properties.fallbacksFor(ModelRole.DESIGN)).isEmpty();
        assertThat(properties.fallbacksFor(ModelRole.REVIEW)).as("unset review uses design's fallbacks").isEmpty();
    }

    @Test
    void reviewUsesItsOwnModelWhenConfiguredAndDesignOtherwise() {
        ModelsProperties inherited = properties(List.of(), CLAUDE, LOCAL_JUDGE);
        ModelsProperties.Role gpt = new ModelsProperties.Role(ModelProvider.OPENAI, "gpt-6.1-sol", null, null, null,
                null, 16000, null, null, null, null, null,
                List.of(Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").maxTokens(4096).settings()),
                RoutingStrategy.BEST_FIT);
        ModelsProperties configured = new ModelsProperties(List.of(), CLAUDE, LOCAL_JUDGE, gpt, null, null, null, null,
                null, null, null, null);
        ModelsProperties noDesign = new ModelsProperties(List.of(), null, LOCAL_JUDGE, null, null, null, null, null,
                null, null, null, null);

        assertThat(inherited.forRole(ModelRole.REVIEW)).isEqualTo(CLAUDE);
        assertThat(inherited.category(ModelRole.REVIEW).settings().model()).isEqualTo("claude-sonnet-5-5");
        assertThat(configured.forRole(ModelRole.REVIEW).model()).isEqualTo("gpt-6.1-sol");
        assertThat(configured.strategies()).containsEntry(ModelRole.REVIEW, RoutingStrategy.BEST_FIT);
        assertThat(configured.fallbacksFor(ModelRole.REVIEW)).singleElement()
                .satisfies(layer -> assertThat(layer.key("max-tokens"))
                        .isEqualTo("factory.models.review.fallbacks[0].max-tokens"));
        assertThat(configured.review()).isEqualTo(gpt);
        assertThatIllegalStateException().isThrownBy(() -> noDesign.forRole(ModelRole.REVIEW))
                .withMessageContaining("factory.models.review");
    }

    @Test
    void bootBindsAnOptionalReviewCategory() {
        this.contexts.withPropertyValues("factory.models.review.provider=openai",
                "factory.models.review.model=gpt-6.1-sol", "factory.models.review.max-tokens=16000").run(context -> {
                    ModelsProperties bound = context.getBean(ModelsProperties.class);
                    assertThat(bound.forRole(ModelRole.REVIEW).provider()).isEqualTo(ModelProvider.OPENAI);
                    assertThat(bound.forRole(ModelRole.REVIEW).model()).isEqualTo("gpt-6.1-sol");
                    assertThat(bound.forRole(ModelRole.REVIEW).maxTokens()).isEqualTo(16000);
                    assertThat(bound.category(ModelRole.REVIEW).key("max-tokens"))
                            .isEqualTo("factory.models.review.max-tokens");
                });
        this.contexts.run(context -> {
            ModelsProperties bound = context.getBean(ModelsProperties.class);
            assertThat(bound.review()).isNull();
            assertThat(bound.forRole(ModelRole.REVIEW).model()).isEqualTo("claude-sonnet-5-5");
        });
    }

    @Test
    void onlyConfiguredCategoriesHaveAStrategyAndAnAgentWithoutModelBudgetsHasNone() {
        Map<String, Map<String, AgentCostBudget>> budgets = new HashMap<>();
        budgets.put("design.components", null);

        ModelsProperties properties = new ModelsProperties(null, null, null, null, null, null, null, budgets, null,
                null, null);

        assertThat(properties.strategies()).isEmpty();
        assertThat(properties.agentCostBudgets()).containsExactly(Map.entry("design.components", Map.of()));
        assertThat(properties.supports(ModelsProperties.class)).isTrue();
        assertThat(properties.supports(RoutingSettings.class)).isFalse();
    }

    @Test
    void fallbacksAndAgentOverridesAreNamedByTheirFullKey() {
        ModelsProperties.Role design = new ModelsProperties.Role(ModelProvider.ANTHROPIC, "claude-sonnet-5-5", null,
                null, null, null, 16000, null, null, null, null, null,
                List.of(Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").maxTokens(4096).settings()), null);
        ModelsProperties properties = new ModelsProperties(List.of(), design, LOCAL_JUDGE, null,
                Map.of("design.components", Models.keys().temperature(0.3).settings()), null, null, null, null, null,
                null);

        assertThat(properties.fallbacksFor(ModelRole.DESIGN)).singleElement()
                .satisfies(layer -> assertThat(layer.key("max-tokens"))
                        .isEqualTo("factory.models.design.fallbacks[0].max-tokens"));
        assertThat(properties.fallbacksFor(ModelRole.REVIEW)).as("unset review uses design's fallbacks").singleElement()
                .satisfies(layer -> assertThat(layer.settings().model())
                        .isEqualTo("qwen3.6:35b-a3b-coding-mtp-q4_K_M"));
        assertThat(properties.agent(AgentId.DESIGN_COMPONENTS)).get()
                .satisfies(layer -> assertThat(layer.key("temperature"))
                        .isEqualTo("factory.models.agents.[design.components].temperature"));
        assertThat(properties.agent(AgentId.READINESS)).isEmpty();
        assertThat(properties.overriddenAgents()).containsExactly("design.components");
    }

    @Test
    void anAgentMergesItsCategoryThenItsPackThenThisEnvironment() {
        ModelsProperties.Role design = new ModelsProperties.Role(ModelProvider.OLLAMA,
                "qwen3.6:35b-a3b-coding-mtp-q4_K_M", 0.7, null, null, null, 4096, null, null, null, null, null, null,
                null);
        ModelsProperties properties = new ModelsProperties(List.of(), design, LOCAL_JUDGE, null,
                Map.of("design.components", Models.keys().temperature(0.2).settings()), null, null, null, null, null,
                null);
        LlmOptions pack = new LlmOptions(null, null, 0.5, 0.9, null, null, 8000, null, null, null, null, null);

        ModelSettings.Merged merged = properties.settingsFor(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, pack);

        assertThat(merged.settings().temperature()).isEqualTo(0.2);
        assertThat(merged.settings().topP()).isEqualTo(0.9);
        assertThat(merged.settings().maxTokens()).isEqualTo(8000);
        assertThat(merged.keyOf("temperature")).isEqualTo("factory.models.agents.[design.components].temperature");
        assertThat(merged.keyOf("top-p")).isEqualTo("llm.top-p in agent pack 'design.components'");
        assertThat(merged.keyOf("model")).isEqualTo("factory.models.design.model");
    }

    @Test
    void bindsBracketedAgentAndModelIdsFallbacksBudgetsAndRouting() {
        Map<String, Object> yaml = Map.ofEntries(
                Map.entry("factory.models.allowed[0]", "claude-sonnet-5-5"),
                Map.entry("factory.models.design.provider", "anthropic"),
                Map.entry("factory.models.design.model", "claude-sonnet-5-5"),
                Map.entry("factory.models.design.max-tokens", "16000"),
                Map.entry("factory.models.design.fallbacks[0].provider", "ollama"),
                Map.entry("factory.models.design.fallbacks[0].model", "qwen3.6:35b-a3b-coding-mtp-q4_K_M"),
                Map.entry("factory.models.design.fallbacks[0].max-tokens", "4096"),
                Map.entry("factory.models.decision.provider", "ollama"),
                Map.entry("factory.models.decision.model", "qwen3:4b-thinking-2507-q4_K_M"),
                Map.entry("factory.models.agents.[design.components].provider", "ollama"),
                Map.entry("factory.models.agents.[design.components].model", "qwen3:4b-thinking-2507-q4_K_M"),
                Map.entry("factory.models.agents.[design.components].top-p", "0.9"),
                Map.entry("factory.models.agents.[design.components].num-ctx", "8192"),
                Map.entry("factory.models.agents.[design.components].think", "false"),
                Map.entry("factory.models.profiles.[claude-sonnet-5-5].input-usd-per-mtok", "2.5"),
                Map.entry("factory.models.profiles.[claude-sonnet-5-5].output-usd-per-mtok", "12.50"),
                Map.entry("factory.models.token-budgets.[claude-sonnet-5-5].per-minute", "400000"),
                Map.entry("factory.models.token-budgets.[claude-sonnet-5-5].per-month", "300000000"),
                Map.entry("factory.models.cost-budgets.[claude-sonnet-5-5].per-day", "25"),
                Map.entry("factory.models.cost-budgets.[claude-sonnet-5-5].per-month", "300.50"),
                Map.entry("factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5].per-call", "0.75"),
                Map.entry("factory.models.agent-cost-budgets.[design.components].[claude-sonnet-5-5].per-day", "15"),
                Map.entry("factory.models.design.strategy", "best-fit"),
                Map.entry("factory.models.decision.strategy", "cheapest"),
                Map.entry("factory.models.routing.cooldown", "30s"),
                Map.entry("factory.models.routing.max-retry-after", "2m"),
                Map.entry("factory.models.routing.budget-aware", "true"),
                Map.entry("factory.models.routing.soft-limit", "0.9"));

        ModelsProperties bound = bind(yaml);

        assertThat(bound.forRole(ModelRole.DESIGN).fallbacks()).singleElement()
                .satisfies(fallback -> {
                    assertThat(fallback.provider()).isEqualTo(ModelProvider.OLLAMA);
                    assertThat(fallback.model()).isEqualTo("qwen3.6:35b-a3b-coding-mtp-q4_K_M");
                    assertThat(fallback.maxTokens()).isEqualTo(4096);
                });
        assertThat(bound.agents()).containsOnlyKeys("design.components");
        ModelSettings components = bound.agents().get("design.components");
        assertThat(components.topP()).isEqualTo(0.9);
        assertThat(components.numCtx()).isEqualTo(8192);
        assertThat(components.think()).isFalse();
        assertThat(bound.profiles().get("claude-sonnet-5-5"))
                .satisfies(prices -> {
                    assertThat(prices.inputUsdPerMtok()).isEqualTo(2.5);
                    assertThat(prices.outputUsdPerMtok()).isEqualTo(12.5);
                });
        assertThat(bound.tokenBudgets()).containsEntry("claude-sonnet-5-5",
                new TokenBudget(400_000L, null, 300_000_000L));
        assertThat(bound.costBudgets()).containsEntry("claude-sonnet-5-5",
                new CostBudget(null, new BigDecimal("25"), new BigDecimal("300.50")));
        assertThat(bound.agentCostBudgets()).containsOnlyKeys("design.components");
        assertThat(bound.agentCostBudgets().get("design.components")).containsOnly(Map.entry("claude-sonnet-5-5",
                new AgentCostBudget(new BigDecimal("0.75"), null, new BigDecimal("15"), null)));
        assertThat(bound.strategies()).containsEntry(ModelRole.DESIGN, RoutingStrategy.BEST_FIT)
                .containsEntry(ModelRole.DECISION, RoutingStrategy.CHEAPEST);
        assertThat(bound.routing().cooldown()).isEqualTo(Duration.ofSeconds(30));
        assertThat(bound.routing().maxRetryAfter()).isEqualTo(Duration.ofMinutes(2));
        assertThat(bound.routing().unauthorizedCooldown()).isEqualTo(Duration.ofMinutes(30));
        assertThat(bound.routing().budgetAware()).isTrue();
        assertThat(bound.routing().softLimit()).isEqualTo(0.9);
    }

    @Test
    void bindsAJudgeRunInsideTheJvmByItsMarkerCoordinateWithItsWindowAndTemplate() {
        String coordinate = "org.modeljars.huggingface:unsloth.qwen3.5-4b-gguf.q4_k_m:3.5.0-q4_k_m.2";

        ModelsProperties bound = bind(Map.of("factory.models.design.provider", "anthropic",
                "factory.models.design.model", "claude-sonnet-5-5", "factory.models.decision.provider", "modeljars",
                "factory.models.decision.model", coordinate, "factory.models.decision.num-ctx", "16384",
                "factory.models.decision.think", "false"));

        ModelSettings judge = bound.category(ModelRole.DECISION).settings();
        assertThat(judge.provider()).isEqualTo(ModelProvider.MODELJARS);
        assertThat(judge.model()).isEqualTo(coordinate);
        assertThat(judge.numCtx()).isEqualTo(16384);
        assertThat(judge.think()).isFalse();
    }

    @Test
    void anEmptyValueClearsTheFallbacksALowerSourceConfigured() {
        Map<String, Object> base = Map.of("factory.models.design.provider", "anthropic",
                "factory.models.design.model", "claude-sonnet-5-5",
                "factory.models.design.fallbacks[0].provider", "ollama",
                "factory.models.design.fallbacks[0].model", "qwen3.6:35b-a3b-coding-mtp-q4_K_M",
                "factory.models.decision.provider", "ollama",
                "factory.models.decision.model", "qwen3:4b-thinking-2507-q4_K_M");

        ModelsProperties cleared = new Binder(
                new MapConfigurationPropertySource(Map.of("factory.models.design.fallbacks", "")),
                new MapConfigurationPropertySource(base)).bind("factory.models", ModelsProperties.class).get();

        assertThat(bind(base).fallbacksFor(ModelRole.DESIGN)).hasSize(1);
        assertThat(cleared.fallbacksFor(ModelRole.DESIGN)).as("how the live tests pin one model").isEmpty();
    }

    @Test
    void refusesBudgetsAndCooldownsBelowZero() {
        assertThatIllegalArgumentException().isThrownBy(() -> new TokenBudget(0L, null, null))
                .withMessageContaining("positive limits");
        assertThatIllegalArgumentException().isThrownBy(() -> new TokenBudget(null, null, -1L))
                .withMessageContaining("per month");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AgentCostBudget(BigDecimal.ZERO, null, BigDecimal.ONE, null))
                .withMessageContaining("positive limits in US dollars, not 0 per call");
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentCostBudget(null, null, null, null))
                .withMessageContaining("at least one of per-call, per-minute, per-day and per-month");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RoutingSettings(Duration.ofSeconds(-1), null, null, false, null))
                .withMessageContaining("negative");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RoutingSettings(null, Duration.ofSeconds(-1), null, false, null))
                .withMessage("Routing cooldowns cannot be negative");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RoutingSettings(null, null, Duration.ofSeconds(-1), false, null))
                .withMessage("Routing cooldowns cannot be negative");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RoutingSettings(null, null, null, true, 1.5))
                .withMessageContaining("soft-limit");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RoutingSettings(null, null, null, true, 0.0))
                .withMessageContaining("above 0");
        assertThatThrownBy(() -> bind(Map.of("factory.models.design.provider", "anthropic",
                "factory.models.design.model", "claude-sonnet-5-5", "factory.models.decision.provider", "ollama",
                "factory.models.decision.model", "qwen3:4b-thinking-2507-q4_K_M",
                "factory.models.token-budgets.[qwen3:4b-thinking-2507-q4_K_M].per-day", "-5")))
                .isInstanceOf(BindException.class)
                .rootCause().hasMessageContaining("positive limits");
        assertThatThrownBy(() -> bind(Map.of("factory.models.design.provider", "anthropic",
                "factory.models.design.model", "claude-sonnet-5-5", "factory.models.decision.provider", "ollama",
                "factory.models.decision.model", "qwen3:4b-thinking-2507-q4_K_M",
                "factory.models.design.strategy", "fastest")))
                .as("an unknown strategy fails binding").isInstanceOf(BindException.class);
    }

    private static ModelsProperties bind(Map<String, Object> yaml) {
        return new Binder(new MapConfigurationPropertySource(yaml)).bind("factory.models", ModelsProperties.class)
                .get();
    }

    private static ModelsProperties properties(List<String> allowed, ModelsProperties.Role design,
            ModelsProperties.Role decision) {
        return new ModelsProperties(allowed, design, decision, null, null, null, null, null, null, null, null);
    }

    private static ModelsProperties.Role role(ModelProvider provider, String model, Integer maxTokens, String effort,
            Integer numCtx) {
        return new ModelsProperties.Role(provider, model, null, null, null, null, maxTokens, effort, numCtx, null,
                null, null, null, null);
    }
}
