package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class RunBudgetTest {

    @Test
    void aStepThatWouldOverspendTheRunIsNotAllowed() {
        RunBudget budget = RunBudget.of(1000).spend(950);

        assertThat(budget.remaining()).isEqualTo(50);
        assertThat(budget.allows(50)).isTrue();
        assertThat(budget.allows(200)).isFalse();
    }

    @Test
    void spendingNeverGoesPastTheLimitOrBackwards() {
        RunBudget budget = RunBudget.of(100).spend(80).spend(80).spend(-5);

        assertThat(budget.spentTokens()).isEqualTo(100);
        assertThat(budget.remaining()).isZero();
    }

    @Test
    void anUnlimitedRunAllowsEverything() {
        RunBudget unlimited = RunBudget.unlimited().spend(1_000_000);

        assertThat(unlimited.limited()).isFalse();
        assertThat(unlimited.allows(Long.MAX_VALUE / 2)).isTrue();
    }

    @Test
    void refusesANonPositiveLimit() {
        assertThatIllegalArgumentException().isThrownBy(() -> RunBudget.of(0));
        assertThatIllegalArgumentException().isThrownBy(() -> new RunBudget(10, -1));
    }
}
