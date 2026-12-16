package com.davidparry.factory.adapter.agent;

import com.davidparry.factory.adapter.readiness.McpCalls;

/**
 * How one MCP tool call ended: {@code traced} when the server answered, {@code unverified} when the
 * call was refused for its agent, and {@code failed} when the server call threw. These are the only
 * values of {@code app.ai.mcp.call}'s outcome tag; the factory's own calls in {@link McpCalls} use
 * the same two that reach a server.
 */
final class McpCallOutcome {

    static final String TRACED = McpCalls.TRACED;

    static final String UNVERIFIED = "unverified";

    static final String FAILED = McpCalls.FAILED;

    private McpCallOutcome() {
    }

    static boolean matched(String outcome) {
        return TRACED.equals(outcome) || FAILED.equals(outcome);
    }
}
