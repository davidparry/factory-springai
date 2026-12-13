package com.davidparry.factory.adapter.cli;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Content;
import io.modelcontextprotocol.spec.McpSchema.TextContent;

/**
 * Calls {@code run_command} on the session's command server. The server already refused a path
 * outside its directory, so the text of a refusal is the answer the agent sees.
 */
public final class CliCalls {

    private CliCalls() {
    }

    public static String run(McpSyncClient client, String command, List<String> arguments) {
        CallToolResult result = client.callTool(new CallToolRequest("run_command",
                Map.of("command", command, "arguments", arguments == null ? List.of() : arguments)));
        String text = text(result);
        if (Boolean.TRUE.equals(result.isError())) {
            return text.isBlank() ? "The command was refused." : text;
        }
        return text;
    }

    static String text(CallToolResult result) {
        if (result.content() == null || result.content().isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Content content : result.content()) {
            if (content instanceof TextContent text) {
                if (!out.isEmpty()) {
                    out.append('\n');
                }
                out.append(text.text());
            }
        }
        return out.toString();
    }
}
