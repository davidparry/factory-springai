package com.davidparry.factory.adapter.agent;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailureException;

/**
 * Refuses an MCP tool call whose agent is missing or is not the one running the step, before the
 * callback reaches {@code callTool}. Each call, refused ones included, is logged with its agent,
 * tool, outcome and call id and counted on its attempt; a call that reached the server is timed.
 * Arguments and the result body stay out of the log.
 */
final class TracedMcpToolCallback implements ToolCallback {

    private static final Logger log = LoggerFactory.getLogger(TracedMcpToolCallback.class);

    private final ToolCallback delegate;

    private final FactoryMcpMetaConverter converter;

    TracedMcpToolCallback(ToolCallback delegate, FactoryMcpMetaConverter converter) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.converter = Objects.requireNonNull(converter, "converter");
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return this.delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return this.delegate.getToolMetadata();
    }

    /** A call without a tool context names no running agent, so it is refused before the tool runs. */
    @Override
    public String call(String toolInput) {
        throw FactoryMcpMetaConverter.unverified("MCP tool call has no tool context");
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        String callId = UUID.randomUUID().toString();
        ToolContext traced = withCall(toolContext, callId);
        String tool = this.delegate.getToolDefinition().name();
        try {
            this.converter.convert(traced);
        }
        catch (StepFailureException refused) {
            record(traced, tool, McpCallOutcome.UNVERIFIED, callId, Duration.ZERO);
            throw refused;
        }
        long started = System.nanoTime();
        try {
            String result = this.delegate.call(toolInput, traced);
            record(traced, tool, McpCallOutcome.TRACED, callId, Duration.ofNanos(System.nanoTime() - started));
            return result;
        }
        catch (RuntimeException failed) {
            record(traced, tool, McpCallOutcome.FAILED, callId, Duration.ofNanos(System.nanoTime() - started));
            throw failed;
        }
    }

    private static ToolContext withCall(ToolContext toolContext, String callId) {
        Map<String, Object> copy = new HashMap<>();
        if (toolContext != null) {
            copy.putAll(toolContext.getContext());
        }
        copy.put(FactoryMcpMetaConverter.CALL, callId);
        return new ToolContext(copy);
    }

    private static void record(ToolContext toolContext, String tool, String outcome, String callId, Duration took) {
        McpCallLedger ledger = toolContext.getContext().get(McpCallLedger.KEY) instanceof McpCallLedger found ? found
                : null;
        String agent = ledger == null ? "none" : ledger.agent().value();
        if (ledger != null) {
            AttemptReport report = ledger.report();
            if (report != null) {
                report.mcpCall(McpCallOutcome.matched(outcome));
            }
            ledger.observer().mcpCalled(ledger.agent(), tool, outcome);
            if (McpCallOutcome.UNVERIFIED.equals(outcome)) {
                ledger.observer().guardrailViolated(ledger.agent(), null, ReasonCode.MCP_UNVERIFIED);
            }
            else {
                ledger.observer().mcpTimed(ledger.agent(), tool, outcome, took);
            }
        }
        log.info("MCP call agent={} tool={} outcome={} call={}", agent, tool, outcome, callId);
    }
}
