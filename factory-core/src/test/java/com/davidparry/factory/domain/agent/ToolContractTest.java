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
