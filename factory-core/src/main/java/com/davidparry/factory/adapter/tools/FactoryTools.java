package com.davidparry.factory.adapter.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.agent.api.tool.Tool;

import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.StepTools;

/**
 * Gives a step's prompt the tools its pack lists, then every MCP tool, each counted, capped and cut
 * as {@link CountedTool} does, and MCP calls guarded by {@link GuardedMcpTool}. A tool id no bean
 * provides fails at startup rather than mid-run. The tool context names the run and the agent, and
 * MCP servers only ever see the agent and the call's id.
 */
public final class FactoryTools implements StepTools {

    private final Map<String, List<Tool>> bound;

    private final Supplier<List<Tool>> mcp;

    private final int cap;

    private final int maxResultTokens;

    private final ToolTrace trace;

    /**
     * @param bound each pack tool id's tools
     * @param mcp the MCP tools the clients discovered, already guarded; looked up on first use
     * @param cap how many times one tool may run in one try
     * @param maxResultTokens a tool result is cut to about this many tokens
     * @param trace told each call's arguments and results
     */
    public FactoryTools(Map<String, List<Tool>> bound, Supplier<List<Tool>> mcp, int cap, int maxResultTokens,
            ToolTrace trace) {
        this.bound = Map.copyOf(bound);
        this.mcp = Objects.requireNonNull(mcp, "mcp");
        this.cap = cap;
        this.maxResultTokens = maxResultTokens;
        this.trace = Objects.requireNonNull(trace, "trace");
    }

    /** Fails when a pack lists a tool no bean provides. */
    public void requireBound(List<AgentPack> packs) {
        for (AgentPack pack : packs) {
            for (String tool : pack.tools()) {
                if (!this.bound.containsKey(tool)) {
                    throw new IllegalStateException("Agent '%s' lists tool '%s', which no bean provides; the tools are %s"
                            .formatted(pack.id().value(), tool, this.bound.keySet()));
                }
            }
        }
    }

    @Override
    public Equipped equip(PromptRunner runner, AgentPack pack, OperationContext context) {
        ToolCalls calls = new ToolCalls(this.cap);
        List<Tool> tools = new ArrayList<>();
        for (String id : pack.tools()) {
            this.bound.getOrDefault(id, List.of())
                    .forEach(tool -> tools.add(new CountedTool(tool, id, calls, this.maxResultTokens, this.trace)));
        }
        for (Tool tool : this.mcp.get()) {
            tools.add(new CountedTool(tool, tool.getDefinition().getName(), calls, this.maxResultTokens, this.trace));
        }
        PromptRunner equipped = runner.withToolCallContext(Map.of(BoardTools.WORK, context.getAgentProcess().getId(),
                FactoryMcpMeta.AGENT, pack.id().value()));
        if (!tools.isEmpty()) {
            equipped = equipped.withTools(tools);
        }
        return new Equipped(equipped, () -> calls.shortfall(pack.toolMinimums()));
    }
}
