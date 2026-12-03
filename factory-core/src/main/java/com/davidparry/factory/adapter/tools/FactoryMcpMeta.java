package com.davidparry.factory.adapter.tools;

import java.util.Map;
import java.util.UUID;

import com.embabel.agent.api.tool.ToolCallContext;
import com.embabel.agent.tools.mcp.ToolCallContextMcpMetaConverter;

/**
 * What an MCP call's {@code params._meta} carries: the running agent and the call's id, and
 * nothing else, so a work id, a requirement or a board object stays on the tool context. The
 * call's id is minted here, not by the model; when the context has one already, that one is sent.
 */
public final class FactoryMcpMeta implements ToolCallContextMcpMetaConverter {

    public static final String AGENT = "factory.agent";

    public static final String CALL = "factory.call";

    @Override
    public Map<String, Object> convert(ToolCallContext context) {
        String agent = text(context.get(AGENT));
        if (agent == null) {
            return Map.of();
        }
        String call = text(context.get(CALL));
        return Map.of(AGENT, agent, CALL, call == null ? UUID.randomUUID().toString() : call);
    }

    static String text(Object value) {
        return value instanceof String text && !text.isBlank() ? text : null;
    }
}
