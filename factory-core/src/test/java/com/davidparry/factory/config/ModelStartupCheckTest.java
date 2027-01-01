package com.davidparry.factory.config;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.io.ByteArrayResource;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.llm.RoutingStrategy;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class ModelStartupCheckTest {

    private static final String SEEDS = """
            priced:
              context-window: 100000
              max-output-tokens: 8000
              input-usd-per-mtok: 1.0
              output-usd-per-mtok: 4.0
            local:
              context-window: 32768
              max-output-tokens: 4096
            """;

    private final ModelProfiles profiles = ModelProfiles.load(
            new ByteArrayResource(SEEDS.getBytes(StandardCharsets.UTF_8)), Map.of());

    private final GuardedChatClientFactory factory = mock(GuardedChatClientFactory.class);

    @Test
    void everyCategoryIsResolvedAgainstItsProfileSoALimitNoModelHonoursFailsStartup() {
        when(this.factory.resolve(ModelRole.DECISION))
                .thenThrow(new IllegalStateException("factory.models.decision.max-tokens: 9000 is over 4096"));

        assertThatIllegalStateException().isThrownBy(() -> check(properties(null, Map.of(), Map.of()))
                .afterSingletonsInstantiated()).withMessageContaining("factory.models.decision.max-tokens");
        verify(this.factory).resolve(ModelRole.DESIGN);
    }

    @Test
    void aCostBudgetOnAModelWithoutPricesFailsStartupBeforeAnyModelIsResolved() {
        ModelsProperties properties = properties(null, Map.of(),
                Map.of("local", new CostBudget(null, BigDecimal.TEN, null)));

        assertThatIllegalStateException().isThrownBy(() -> check(properties).afterSingletonsInstantiated())
                .withMessageContaining("factory.models.cost-budgets.[local] needs the model's prices");
        verifyNoInteractions(this.factory);
    }

    @Test
    void anAgentCostBudgetOnAModelWithoutPricesFailsStartupBeforeAnyModelIsResolved() {
        ModelsProperties properties = properties(null, Map.of(), Map.of(),
                Map.of("design.components", Map.of("local", new AgentCostBudget(new BigDecimal("0.50"), null, null,
                        null))));

        assertThatIllegalStateException().isThrownBy(() -> check(properties).afterSingletonsInstantiated())
                .withMessageContaining("factory.models.agent-cost-budgets.[design.components].[local] needs the "
                        + "model's prices");
        verifyNoInteractions(this.factory);
    }

    @Test
    void routingThatWouldDoNothingAsWrittenIsLogged(CapturedOutput output) {
        check(properties(new RoutingSettings(null, null, null, true, null), Map.of(), Map.of()))
                .afterSingletonsInstantiated();

        assertThat(output).contains("factory.models.routing.budget-aware is on, but no factory.models.token-budgets")
                .contains("factory.models.decision.strategy is cheapest, but model 'local' has no prices")
                .doesNotContain("model 'priced' has no prices");
    }

    @Test
    void budgetAwareRoutingWithABudgetIsQuiet(CapturedOutput output) {
        check(properties(new RoutingSettings(null, null, null, true, null),
                Map.of("priced", new TokenBudget(null, 1_000_000L, null)), Map.of())).afterSingletonsInstantiated();
        check(properties(new RoutingSettings(null, null, null, true, null), Map.of(),
                Map.of("priced", new CostBudget(null, new BigDecimal("50.00"), null)))).afterSingletonsInstantiated();

        assertThat(output).doesNotContain("budget-aware is on");
        check(properties(new RoutingSettings(null, null, null, false, null), Map.of(), Map.of()))
                .afterSingletonsInstantiated();
        assertThat(output).doesNotContain("budget-aware is on");
    }

    private ModelStartupCheck check(ModelsProperties properties) {
        return new ModelStartupCheck(properties, this.profiles, this.factory);
    }

    private static ModelsProperties properties(RoutingSettings routing, Map<String, TokenBudget> tokenBudgets,
            Map<String, CostBudget> costBudgets) {
        return properties(routing, tokenBudgets, costBudgets, Map.of());
    }

    /** Design runs as configured on the priced model; decision prefers the cheapest, which is the local one. */
    private static ModelsProperties properties(RoutingSettings routing, Map<String, TokenBudget> tokenBudgets,
            Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentCostBudgets) {
        ModelsProperties.Role design = new ModelsProperties.Role(ModelProvider.ANTHROPIC, "priced", null, null, null,
                null, null, null, null, null, null, null, null, null);
        ModelsProperties.Role decision = new ModelsProperties.Role(ModelProvider.OLLAMA, "local", null, null, null,
                null, null, null, null, null, null, null, List.of(), RoutingStrategy.CHEAPEST);
        return new ModelsProperties(List.of(), design, decision, null, null, tokenBudgets, costBudgets,
                agentCostBudgets, routing, null, null);
    }
}
