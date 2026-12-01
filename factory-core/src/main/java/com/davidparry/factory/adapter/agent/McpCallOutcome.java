package com.davidparry.factory.adapter.agent;

/**
 * How one MCP tool call ended: {@code traced} when the server answered, {@code unverified} when the
 * call was refused for its agent, and {@code failed} when the server call threw. These are the only
 * values of {@code app.ai.mcp.call}'s outcome tag.
 */
final class McpCallOutcome {

    static final String TRACED = "traced";

    static final String UNVERIFIED = "unverified";

    static final String FAILED = "failed";

    private McpCallOutcome() {
    }

    static boolean matched(String outcome) {
        return TRACED.equals(outcome) || FAILED.equals(outcome);
    }
}
