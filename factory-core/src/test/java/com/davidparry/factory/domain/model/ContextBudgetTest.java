package com.davidparry.factory.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ContextBudgetTest {

    @Test
    void whatIsLeftForMemoryIsTheUsableWindowLessFixedReservedAndTask() {
        ContextBudget budget = ContextBudget.plan("readiness", "qwen3:4b-thinking-2507-q4_K_M", 16384, 2000, 1500);

        assertThat(budget.promptCeiling()).as("a request may grow until only the reply's room is left")
                .isEqualTo(16384 - 1500);
        assertThat(budget.availableForMemory(400)).isEqualTo(16384 - 2000 - 1500 - 400);
        assertThat(budget.availableForMemory(20000)).as("a task that cannot fit leaves a negative balance")
                .isNegative();
    }

    @Test
    void anAgentWhoseFixedCostAndReserveExceedTheWindowFailsAtComposition() {
        assertThatIllegalStateException()
                .isThrownBy(() -> ContextBudget.plan("design.components", "qwen3:4b-thinking-2507-q4_K_M", 16384, 3000,
                        16000))
                .withMessageContaining("design.components")
                .withMessageContaining("qwen3:4b-thinking-2507-q4_K_M")
                .withMessageContaining("3000")
                .withMessageContaining("16000")
                .withMessageContaining("16384");
    }

    @Test
    void anExactFitIsAllowed() {
        assertThat(ContextBudget.plan("a", "m", 100, 60, 40).availableForMemory(0)).isZero();
    }

    @Test
    void refusesNonsensicalParts() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextBudget(0, 0, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextBudget(100, -1, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextBudget(100, 0, -1));
    }

    @Test
    void unboundedLeavesRoomForAnything() {
        assertThat(ContextBudget.unbounded().promptCeiling()).isGreaterThan(1_000_000_000);
    }
}
