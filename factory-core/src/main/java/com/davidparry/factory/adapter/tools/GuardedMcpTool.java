package com.davidparry.factory.adapter.tools;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.embabel.agent.api.tool.DelegatingTool;
import com.embabel.agent.api.tool.Tool;
import com.embabel.agent.api.tool.ToolCallContext;

import com.davidparry.factory.adapter.pass.StepFailedException;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;

/**
 * Refuses an MCP tool call whose tool context does not carry the agent running the step, before the
 * call leaves the factory, and fails the step's try with {@code mcp-unverified}. Every call, refused
 * ones too, is logged with its agent, tool, outcome and call id, and reported; its arguments and
 * result stay out of the log.
 */
public final class GuardedMcpTool implements DelegatingTool {

    public static final String TRACED = "traced";

    public static final String FAILED = "failed";

    public static final String UNVERIFIED = "unverified";

    private static final Logger log = LoggerFactory.getLogger(GuardedMcpTool.class);

    private final Tool delegate;

    private final Report report;

    /** @param report told each call's agent, tool and outcome */
    public GuardedMcpTool(Tool delegate, Report report) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.report = Objects.requireNonNull(report, "report");
    }

    @Override
    public Tool getDelegate() {
        return this.delegate;
    }

    @Override
    public Definition getDefinition() {
        return this.delegate.getDefinition();
    }

    @Override
    public Metadata getMetadata() {
        return this.delegate.getMetadata();
    }

    @Override
    public Result call(String input) {
        return call(input, ToolCallContext.EMPTY);
    }

    @Override
    public Result call(String input, ToolCallContext context) {
        String tool = this.delegate.getDefinition().getName();
        String call = UUID.randomUUID().toString();
        String agent = FactoryMcpMeta.text(context.get(FactoryMcpMeta.AGENT));
        if (agent == null) {
            record("none", tool, UNVERIFIED, call);
            throw new StepFailedException(new StepFailure.Fatal(ReasonCode.MCP_UNVERIFIED,
                    "MCP tool call has no agent"));
        }
        Map<String, Object> traced = new HashMap<>(context.toMap());
        traced.put(FactoryMcpMeta.CALL, call);
        Result result = this.delegate.call(input, ToolCallContext.of(traced));
        record(agent, tool, result instanceof Result.Error ? FAILED : TRACED, call);
        return result;
    }

    private void record(String agent, String tool, String outcome, String call) {
        this.report.called(agent, tool, outcome);
        log.info("MCP call agent={} tool={} outcome={} call={}", agent, tool, outcome, call);
    }

    /** Hears each call's agent, tool and outcome. */
    @FunctionalInterface
    public interface Report {

        void called(String agent, String tool, String outcome);
    }
}
