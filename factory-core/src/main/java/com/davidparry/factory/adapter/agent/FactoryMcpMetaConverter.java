package com.davidparry.factory.adapter.agent;

import java.util.Map;
import java.util.UUID;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

/**
 * The only converter MCP callbacks use: {@code params._meta} gets the running agent and the call's
 * id, and nothing else, so a work id, a requirement or a board slice stays on the tool context.
 *
 * <p>A missing agent, or one that is not the agent running the step, fails the call here, before
 * {@code callTool}. The per-call id is minted by the callback, not by the model; when the context
 * already has one, that id is the one that is sent.
 */
public final class FactoryMcpMetaConverter implements ToolContextToMcpMetaConverter {

    public static final String AGENT = "factory.agent";

    public static final String CALL = "factory.call";

    @Override
    public Map<String, Object> convert(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            throw unverified("MCP tool call has no tool context");
        }
        Map<String, Object> context = toolContext.getContext();
        String agent = text(context.get(AGENT));
        if (agent == null) {
            throw unverified("MCP tool call has no agent");
        }
        if (!(context.get(McpCallLedger.KEY) instanceof McpCallLedger ledger)) {
            throw unverified("MCP tool call has no running agent");
        }
        if (!ledger.agent().value().equals(agent)) {
            throw unverified("MCP tool call agent does not match the running agent");
        }
        String call = text(context.get(CALL));
        if (call == null) {
            call = UUID.randomUUID().toString();
        }
        return Map.of(AGENT, agent, CALL, call);
    }

    private static String text(Object value) {
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        return null;
    }

    private static StepFailureException unverified(String detail) {
        return new StepFailureException(new StepFailure.Fatal(ReasonCode.MCP_UNVERIFIED, detail));
    }
}
