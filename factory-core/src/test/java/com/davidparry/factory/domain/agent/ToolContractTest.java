package com.davidparry.factory.domain.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ToolContractTest {

    private final ToolId board = new ToolId("board");

    private final ToolId memory = new ToolId("memory");

    @Test
    void noneIsNeverUnmet() {
        ToolContract none = ToolContract.none();

        assertThat(none.isEmpty()).isTrue();
        assertThat(none.unmet(Map.of())).isEmpty();
        assertThat(none.unmet(Map.of(this.board, 3))).isEmpty();
        assertThat(none.checkedAgainst(List.of())).isSameAs(none);
        assertThat(none.checkedAgainst(null)).isSameAs(none);
        assertThat(none.maximum(this.board)).isZero();
    }

    @Test
    void aMaximumCapsItsToolAloneAndAsksForNoCalls() {
        ToolContract capped = new ToolContract(null, Map.of(this.board, 2));

        assertThat(capped.isEmpty()).isFalse();
        assertThat(capped.minimums()).isEmpty();
        assertThat(capped.maximum(this.board)).isEqualTo(2);
        assertThat(capped.maximum(this.memory)).as("a tool without a maximum is not capped").isZero();
        assertThat(capped.unmet(null)).isEmpty();
    }

    @Test
    void aToolMayNeedAsManyCallsAsItAllowsButNoMore() {
        assertThat(new ToolContract(Map.of(this.board, 2), Map.of(this.board, 2)).maximum(this.board)).isEqualTo(2);
        assertThat(new ToolContract(Map.of(this.memory, 3), Map.of(this.board, 1)).minimums())
                .containsOnly(Map.entry(this.memory, 3));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ToolContract(Map.of(this.board, 3), Map.of(this.board, 2)))
                .withMessage("tool 'board' needs at least 3 calls but allows at most 2");
    }

    @Test
    void zeroAndMissingMaximumsAreRejected() {
        Map<ToolId, Integer> missing = new LinkedHashMap<>();
        missing.put(this.board, null);

        assertThatIllegalArgumentException().isThrownBy(() -> new ToolContract(Map.of(), Map.of(this.board, 0)))
                .withMessage("tool 'board' needs a maximum of at least 1");
        assertThatIllegalArgumentException().isThrownBy(() -> new ToolContract(Map.of(), missing))
                .withMessage("tool 'board' needs a maximum of at least 1");
    }

    @Test
    void aMaximumForAToolOutsideTheSpecIsRejected() {
        ToolContract contract = new ToolContract(Map.of(this.board, 1), Map.of(this.memory, 1, this.board, 2));

        assertThat(contract.checkedAgainst(List.of(this.board, this.memory))).isSameAs(contract);
        assertThatIllegalArgumentException().isThrownBy(() -> contract.checkedAgainst(List.of(this.board)))
                .withMessage("tool limits [memory] are not tools of this agent; tools are [board]");
    }

    @Test
    void aToolAtItsMinimumIsClearAndEachShortToolIsNamed() {
        Map<ToolId, Integer> minimums = new LinkedHashMap<>();
        minimums.put(this.board, 1);
        minimums.put(this.memory, 2);
        ToolContract contract = new ToolContract(minimums);

        assertThat(contract.unmet(Map.of(this.board, 1, this.memory, 2))).isEmpty();
        assertThat(contract.unmet(Map.of(this.board, 1))).singleElement().satisfies(shortfall -> {
            assertThat(shortfall.tool()).isEqualTo(this.memory);
            assertThat(shortfall.detail()).isEqualTo("memory 0/2");
        });
        assertThat(contract.unmet(Map.of())).extracting(ToolContract.Shortfall::detail)
                .containsExactly("board 0/1", "memory 0/2");
    }

    @Test
    void zeroAndNegativeMinimumsAreRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ToolContract(Map.of(this.board, 0)))
                .withMessageContaining("board")
                .withMessageContaining("at least 1");
        assertThatIllegalArgumentException().isThrownBy(() -> new ToolContract(Map.of(this.board, -1)))
                .withMessageContaining("at least 1");
    }

    @Test
    void aMinimumForAToolOutsideTheSpecIsRejected() {
        ToolContract contract = new ToolContract(Map.of(this.board, 1));

        assertThatIllegalArgumentException().isThrownBy(() -> contract.checkedAgainst(List.of(this.memory)))
                .withMessageContaining("board")
                .withMessageContaining("memory");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> AgentSpec.of(AgentId.READINESS, String.class, String.class)
                        .modelRole(ModelRole.DECISION)
                        .systemPrompt("You are the judge.")
                        .userMessage(input -> input)
                        .toolContract(contract)
                        .build())
                .withMessageContaining("board");
    }
}
