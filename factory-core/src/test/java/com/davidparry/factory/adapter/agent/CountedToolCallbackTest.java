package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

import com.davidparry.factory.domain.agent.ToolId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CountedToolCallbackTest {

    private static final Consumer<ToolId> NO_REFUSALS = tool -> {
        throw new AssertionError("no call is past a maximum");
    };

    private final ToolId board = new ToolId("board");

    @Test
    void bothCallOverloadsIncrementThePackId() {
        ToolCallLedger ledger = new ToolCallLedger();
        CountedToolCallback counted = new CountedToolCallback(tool("ok", new AtomicInteger()), this.board, 0,
                NO_REFUSALS);
        ToolContext context = new ToolContext(Map.of(ToolCallLedger.KEY, ledger));

        assertThat(counted.call("{}", context)).isEqualTo("ok");
        CountedToolCallback.withLedger(ledger, () -> assertThat(counted.call("{}")).isEqualTo("ok"));

        assertThat(ledger.counts()).containsExactly(Map.entry(this.board, 2));
        assertThat(counted.getToolDefinition().name()).isEqualTo("boardLast");
        assertThat(counted.getToolMetadata().returnDirect()).isFalse();
    }

    @Test
    void aThrownDelegateStillCounts() {
        ToolCallLedger ledger = new ToolCallLedger();
        CountedToolCallback counted = new CountedToolCallback(toolThatThrows(), this.board, 0, NO_REFUSALS);

        assertThatThrownBy(() -> counted.call("{}", new ToolContext(Map.of(ToolCallLedger.KEY, ledger))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");
        assertThat(ledger.counts()).containsExactly(Map.entry(this.board, 1));
    }

    @Test
    void aContextWithoutALedgerStillReturnsTheResult() {
        CountedToolCallback counted = new CountedToolCallback(tool("ok", new AtomicInteger()), this.board, 1,
                NO_REFUSALS);

        assertThat(counted.call("{}", new ToolContext(Map.of()))).isEqualTo("ok");
        assertThat(counted.call("{}")).isEqualTo("ok");
        assertThat(counted.call("{}", null)).as("nothing counts the calls, so nothing caps them").isEqualTo("ok");
    }

    @Test
    void aCallPastTheMaximumIsAnswered() {
        ToolCallLedger ledger = new ToolCallLedger();
        AtomicInteger runs = new AtomicInteger();
        List<ToolId> refused = new ArrayList<>();
        CountedToolCallback counted = new CountedToolCallback(tool("ok", runs), this.board, 2, refused::add);
        ToolContext context = new ToolContext(Map.of(ToolCallLedger.KEY, ledger));

        assertThat(counted.call("{}", context)).isEqualTo("ok");
        assertThat(counted.call("{}", context)).isEqualTo("ok");
        String third = counted.call("{}", context);

        assertThat(third).isEqualTo(
                "tool-max: board may run at most 2 times in this call, and it has. Answer with what it returned.");
        assertThat(runs).as("the refused call did not run the tool").hasValue(2);
        assertThat(ledger.counts()).as("a refused call is not a run").containsExactly(Map.entry(this.board, 2));
        assertThat(refused).containsExactly(this.board);
    }

    @Test
    void aDirectCallPastTheMaximumIsAnsweredToo() {
        ToolCallLedger ledger = new ToolCallLedger();
        AtomicInteger runs = new AtomicInteger();
        List<ToolId> refused = new ArrayList<>();
        CountedToolCallback counted = new CountedToolCallback(tool("ok", runs), this.board, 1, refused::add);

        CountedToolCallback.withLedger(ledger, () -> {
            assertThat(counted.call("{}")).isEqualTo("ok");
            assertThat(counted.call("{}")).startsWith("tool-max: board may run at most 1 times");
        });

        assertThat(runs).hasValue(1);
        assertThat(refused).containsExactly(this.board);
    }

    @Test
    void aLedgerSetForADirectCallIsRestoredAfterANestedOne() {
        ToolCallLedger outer = new ToolCallLedger();
        ToolCallLedger inner = new ToolCallLedger();
        CountedToolCallback counted = new CountedToolCallback(tool("ok", new AtomicInteger()), this.board, 0,
                NO_REFUSALS);

        CountedToolCallback.withLedger(outer, () -> {
            CountedToolCallback.withLedger(inner, () -> counted.call("{}"));
            counted.call("{}");
        });
        counted.call("{}");

        assertThat(inner.counts()).containsExactly(Map.entry(this.board, 1));
        assertThat(outer.counts()).containsExactly(Map.entry(this.board, 1));
    }

    @Test
    void aContextValueThatIsNotALedgerFallsBackToTheDirectOne() {
        ToolCallLedger ledger = new ToolCallLedger();
        CountedToolCallback counted = new CountedToolCallback(tool("ok", new AtomicInteger()), this.board, 0,
                NO_REFUSALS);

        CountedToolCallback.withLedger(ledger,
                () -> counted.call("{}", new ToolContext(Map.of(ToolCallLedger.KEY, "not a ledger"))));

        assertThat(ledger.counts()).containsExactly(Map.entry(this.board, 1));
    }

    private static ToolCallback tool(String result, AtomicInteger runs) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name("boardLast").description("Board").inputSchema("{}").build();
            }

            @Override
            public String call(String toolInput) {
                runs.incrementAndGet();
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
