package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.model.ModelProfile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CostBudgetTest {

    @Test
    void limitsAreCountedInMicroDollars() {
        CostBudget budget = new CostBudget(null, new BigDecimal("25"), new BigDecimal("300.50"));

        assertThat(budget.limitMicros(SpendWindow.MINUTE)).isNull();
        assertThat(budget.limitMicros(SpendWindow.DAY)).isEqualTo(25_000_000L);
        assertThat(budget.limitMicros(SpendWindow.MONTH)).isEqualTo(300_500_000L);
        assertThat(new CostBudget(new BigDecimal("0.0000001"), null, null).limitMicros(SpendWindow.MINUTE))
                .as("a limit below a micro-dollar still allows one").isEqualTo(1L);
    }

    @Test
    void refusesALimitOfNothingOrLess() {
        assertThatIllegalArgumentException().isThrownBy(() -> new CostBudget(BigDecimal.ZERO, null, null))
                .withMessageContaining("positive limits in US dollars");
        assertThatIllegalArgumentException().isThrownBy(() -> new CostBudget(null, null, new BigDecimal("-1")))
                .withMessageContaining("per month");
    }

    @Test
    void aBudgetNeedsAModelWithPrices() {
        ModelProfiles profiles = new ModelProfiles(Map.of(
                "claude-sonnet-5-5", ModelProfile.builder("claude-sonnet-5-5").contextWindow(1_000_000)
                        .maxOutputTokens(128_000).prices(2.0, 10.0).build(),
                "mystery:7b", ModelProfile.builder("mystery:7b").contextWindow(8192).maxOutputTokens(2048).build()));
        CostBudget daily = new CostBudget(null, BigDecimal.TEN, null);

        assertThatCode(() -> CostBudget.requirePriced(Map.of("claude-sonnet-5-5", daily), profiles))
                .doesNotThrowAnyException();
        assertThatIllegalStateException()
                .isThrownBy(() -> CostBudget.requirePriced(Map.of("mystery:7b", daily), profiles))
                .withMessageContaining("factory.models.cost-budgets.[mystery:7b]")
                .withMessageContaining("input-usd-per-mtok and output-usd-per-mtok");
        assertThatIllegalStateException()
                .isThrownBy(() -> CostBudget.requirePriced(Map.of("claude-opus-5-5", daily), profiles))
                .as("a model with no profile at all").withMessageContaining("claude-opus-5-5");
    }

    @Test
    void anAgentBudgetNeedsAPricedModel() {
        ModelProfiles profiles = new ModelProfiles(Map.of(
                "claude-sonnet-5-5", ModelProfile.builder("claude-sonnet-5-5").contextWindow(1_000_000)
                        .maxOutputTokens(128_000).prices(2.0, 10.0).build(),
                "mystery:7b", ModelProfile.builder("mystery:7b").contextWindow(8192).maxOutputTokens(2048).build()));
        AgentCostBudget daily = new AgentCostBudget(null, BigDecimal.TEN, null, null);

        assertThatCode(() -> AgentCostBudget.requirePriced(
                Map.of("readiness", Map.of("claude-sonnet-5-5", daily), "design.components",
                        Map.of("claude-sonnet-5-5", daily)),
                profiles)).doesNotThrowAnyException();
        assertThatIllegalStateException()
                .isThrownBy(() -> AgentCostBudget.requirePriced(Map.of("readiness", Map.of("mystery:7b", daily)),
                        profiles))
                .withMessageContaining("factory.models.agent-cost-budgets.[readiness].[mystery:7b]");
    }
}
