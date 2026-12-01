package com.davidparry.factory.adapter.agent;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import com.davidparry.factory.domain.agent.ToolId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CountedToolCallbackTest {

    private final ToolId board = new ToolId("board");

    @Test
    void bothCallOverloadsIncrementThePackId() {
        ToolCallLedger ledger = new ToolCallLedger();
        CountedToolCallback counted = new CountedToolCallback(tool("ok"), this.board);
        ToolContext context = new ToolContext(Map.of(ToolCallLedger.KEY, ledger));

        assertThat(counted.call("{}", context)).isEqualTo("ok");
        CountedToolCallback.withLedger(ledger, () -> assertThat(counted.call("{}")).isEqualTo("ok"));

        assertThat(ledger.counts()).containsExactly(Map.entry(this.board, 2));
    }

    @Test
    void aThrownDelegateStillCounts() {
        ToolCallLedger ledger = new ToolCallLedger();
        CountedToolCallback counted = new CountedToolCallback(toolThatThrows(), this.board);

        assertThatThrownBy(() -> counted.call("{}", new ToolContext(Map.of(ToolCallLedger.KEY, ledger))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");
        assertThat(ledger.counts()).containsExactly(Map.entry(this.board, 1));
    }

    @Test
    void aContextWithoutALedgerStillReturnsTheResult() {
        CountedToolCallback counted = new CountedToolCallback(tool("ok"), this.board);

        assertThat(counted.call("{}", new ToolContext(Map.of()))).isEqualTo("ok");
        assertThat(counted.call("{}")).isEqualTo("ok");
    }

    private static ToolCallback tool(String result) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name("boardLast").description("Board").inputSchema("{}").build();
            }

            @Override
            public String call(String toolInput) {
                return result;
            }
        };
    }

    private static ToolCallback toolThatThrows() {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name("boardLast").description("Board").inputSchema("{}").build();
            }

            @Override
            public String call(String toolInput) {
                throw new IllegalStateException("boom");
            }
        };
    }
}
