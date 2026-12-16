package com.davidparry.factory.adapter.readiness;

import java.time.Duration;
import java.util.Objects;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;

/**
 * The calls the factory makes on its local MCP servers itself, outside a model's tool loop: the
 * clone in {@link GitCalls} and the project lookup in {@link ClientCalls}. Each is counted and
 * timed under the step it serves and the tool it calls, {@link #TRACED} when the server answered
 * and {@link #FAILED} when the call threw or the server reported an error.
 */
public final class McpCalls {

    /** The outcome of a call the server answered. */
    public static final String TRACED = "traced";

    /** The outcome of a call that threw, or that the server answered with an error. */
    public static final String FAILED = "failed";

    private McpCalls() {
    }

    public static CallToolResult call(McpSyncClient client, CallToolRequest request, AgentId step,
            AgentObserver observer) {
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(observer, "observer");
        long started = System.nanoTime();
        String outcome = FAILED;
        try {
            CallToolResult result = client.callTool(request);
            if (!Boolean.TRUE.equals(result.isError())) {
                outcome = TRACED;
            }
            return result;
        }
        finally {
            observer.mcpCalled(step, request.name(), outcome);
            observer.mcpTimed(step, request.name(), outcome, Duration.ofNanos(System.nanoTime() - started));
        }
    }
}
