package com.davidparry.factory.adapter.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.tool.Tool;
import com.embabel.agent.api.tool.ToolCallContext;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;

import com.davidparry.factory.adapter.pass.StepFailedException;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolDecoratorsTest {

    private static final ToolCallContext AGENT = ToolCallContext.of(Map.of(FactoryMcpMeta.AGENT, "design.components"));

    @Test
    void aCountedToolCountsUnderItsPackIdAndCutsALongResult() {
        ToolCalls calls = new ToolCalls(5);
        List<String> traced = new ArrayList<>();
        Tool lookup = Tool.Companion.of("boardLast", "Read the board", Tool.Metadata.Companion.create(),
                (input, context) -> Tool.Result.Companion.text("x".repeat(40)));
        CountedTool counted = new CountedTool(lookup, BoardTools.ID, calls, 5,
                (agent, tool, input, raw, shown) -> traced.add(agent + "|" + tool + "|" + input + "|" + raw.length()
                        + "|" + shown));

        Tool.Result result = counted.call("{\"kind\":\"risks\"}", AGENT);

        assertThat(counted.getDelegate()).isSameAs(lookup);
        assertThat(counted.getDefinition().getName()).isEqualTo("boardLast");
        assertThat(counted.getMetadata()).isEqualTo(lookup.getMetadata());
        assertThat(calls.count(BoardTools.ID)).isEqualTo(1);
        assertThat(result).isInstanceOfSatisfying(Tool.Result.Text.class, text -> assertThat(text.getContent())
                .isEqualTo("x".repeat(20) + "\n[Tool result cut to 5 of about 10 tokens.]"));
        assertThat(traced).containsExactly("design.components|boardLast|{\"kind\":\"risks\"}|40|" + "x".repeat(20)
                + "\n[Tool result cut to 5 of about 10 tokens.]");
    }

    @Test
    void anArtifactKeepsItsArtifactAndAnErrorIsShownAsItIs() {
        ToolCalls calls = new ToolCalls(5);
        List<String> raw = new ArrayList<>();
        Object artifact = new Object();
        CountedTool withArtifact = new CountedTool(Tool.create("report", "A report",
                input -> Tool.Result.Companion.withArtifact("short", artifact)), "report", calls, 10,
                (agent, tool, input, kept, shown) -> raw.add(agent + "|" + kept));
        CountedTool failing = new CountedTool(Tool.create("lookup", "A lookup",
                input -> Tool.Result.Companion.error("no such page")), "lookup", calls, 10,
                (agent, tool, input, kept, shown) -> raw.add(agent + "|" + kept));

        Tool.Result kept = withArtifact.call("{}");
        Tool.Result error = failing.call("{}", ToolCallContext.EMPTY);

        assertThat(kept).isInstanceOfSatisfying(Tool.Result.WithArtifact.class, result -> {
            assertThat(result.getContent()).isEqualTo("short");
            assertThat(result.getArtifact()).isSameAs(artifact);
        });
        assertThat(error).isInstanceOf(Tool.Result.Error.class);
        assertThat(raw).containsExactly("null|short", "null|error: no such page");
        assertThat(CountedTool.cap(null, 3)).isNull();
        assertThat(CountedTool.cap("four", 1)).isEqualTo("four");
        assertThatThrownBy(() -> new CountedTool(withArtifact, "report", calls, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new CountedTool(withArtifact, "report", calls, 1).call("{}")).isNotNull();
    }

    @Test
    void aToolPastItsCapStopsTheTryAndAMissingMinimumFailsIt() {
        ToolCalls calls = new ToolCalls(2);
        calls.record("board");
        calls.record("board");

        assertThatThrownBy(() -> calls.record("board")).isInstanceOfSatisfying(StepFailedException.class,
                failed -> assertThat(failed.failure()).isEqualTo(new StepFailure.Semantic(ReasonCode.TOOL_LIMIT,
                        "the model called board more than 2 times")));
        assertThat(calls.shortfall(Map.of("board", 2))).isEmpty();
        assertThat(calls.shortfall(Map.of("search", 1, "board", 4))).contains(new StepFailure.Semantic(
                ReasonCode.TOOL_MINIMUM, "board ran 3 of 4 times, search ran 0 of 1 times"));
        assertThatThrownBy(() -> new ToolCalls(0)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A tool's call cap must be at least 1, not 0");
    }

    @Test
    void anMcpCallWithoutTheAgentIsRefusedBeforeItLeaves() {
        List<String> reported = new ArrayList<>();
        List<ToolCallContext> sent = new ArrayList<>();
        Tool mcp = Tool.Companion.of("search", "Search the wiki", Tool.Metadata.Companion.create(),
                (input, context) -> {
                    sent.add(context);
                    return input.isEmpty() ? Tool.Result.Companion.error("empty") : Tool.Result.Companion.text("hit");
                });
        GuardedMcpTool guarded = new GuardedMcpTool(mcp, (agent, tool, outcome) -> reported.add(agent + "|" + tool
                + "|" + outcome));

        assertThatThrownBy(() -> guarded.call("{}")).isInstanceOfSatisfying(StepFailedException.class,
                failed -> assertThat(failed.failure().reason()).isEqualTo(ReasonCode.MCP_UNVERIFIED.code()));
        assertThat(guarded.call("{}", AGENT)).isInstanceOf(Tool.Result.Text.class);
        assertThat(guarded.call("", AGENT)).isInstanceOf(Tool.Result.Error.class);

        assertThat(reported).containsExactly("none|search|unverified", "design.components|search|traced",
                "design.components|search|failed");
        assertThat(sent).hasSize(2).allSatisfy(context -> assertThat((String) context.get(FactoryMcpMeta.CALL))
                .isNotBlank());
        assertThat(guarded.getDelegate()).isSameAs(mcp);
        assertThat(guarded.getDefinition().getName()).isEqualTo("search");
        assertThat(guarded.getMetadata()).isEqualTo(mcp.getMetadata());
    }

    @Test
    void theMcpMetaCarriesOnlyTheAgentAndTheCall() {
        FactoryMcpMeta meta = new FactoryMcpMeta();

        assertThat(meta.convert(ToolCallContext.of(Map.of(FactoryMcpMeta.AGENT, "readiness", FactoryMcpMeta.CALL,
                "call-1", BoardTools.WORK, "REQ-1")))).containsExactlyInAnyOrderEntriesOf(Map.of(FactoryMcpMeta.AGENT,
                        "readiness", FactoryMcpMeta.CALL, "call-1"));
        assertThat(meta.convert(AGENT)).containsEntry(FactoryMcpMeta.AGENT, "design.components")
                .containsKey(FactoryMcpMeta.CALL);
        assertThat(meta.convert(ToolCallContext.of(Map.of(FactoryMcpMeta.AGENT, " ")))).isEmpty();
        assertThat(meta.convert(ToolCallContext.EMPTY)).isEmpty();
    }

    @Test
    void theBoardShowsTheNewestObjectOfAKindOnTheCallingRun() {
        AgentPlatform platform = mock(AgentPlatform.class);
        AgentProcess process = mock(AgentProcess.class);
        when(platform.getAgentProcess("REQ-1")).thenReturn(process);
        when(process.last(RequirementsDocument.class)).thenReturn(new RequirementsDocument("Charge the card."));
        BoardTools board = new BoardTools(platform, JsonMapper.builder().build());
        ToolCallContext run = ToolCallContext.of(Map.of(BoardTools.WORK, "REQ-1"));

        assertThat(board.boardLast(" requirements ", run)).isEqualTo("requirements:\n{\"text\":\"Charge the card.\"}");
        assertThat(board.boardLast("risks", run)).isEqualTo("The board has no risks yet.");
        assertThat(board.boardLast("secrets-of-another-run-that-go-on-and-on-and-on", run))
                .isEqualTo("Kind 'secrets-of-another-run-that-go-on-and-on' is not on the board; the kinds are "
                        + "[components, decisions, requirements, risks, survey, task-plan, technical-design, "
                        + "technical-design-document].");
        assertThat(board.boardLast(null, run)).startsWith("Kind 'null' is not on the board");
        assertThat(board.boardLast("risks", ToolCallContext.of(Map.of(BoardTools.WORK, "REQ-2"))))
                .isEqualTo("The board is not available to this call.");
        assertThat(board.boardLast("risks", ToolCallContext.EMPTY)).isEqualTo("The board is not available to this call.");
        assertThat(board.boardLast("risks", null)).isEqualTo("The board is not available to this call.");
    }
}
