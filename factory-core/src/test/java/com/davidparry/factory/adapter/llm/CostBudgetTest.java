package com.davidparry.factory.adapter.llm;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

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
}
