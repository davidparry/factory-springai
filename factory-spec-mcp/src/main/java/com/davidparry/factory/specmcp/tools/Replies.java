package com.davidparry.factory.specmcp.tools;

import com.davidparry.factory.specmcp.catalog.JsonText;

import io.modelcontextprotocol.spec.McpSchema.CallToolResult;

/**
 * Tool replies: a report as indented JSON, or a refusal as plain text marked as an error. Advice is worded
 * for whoever holds the tools: the catalog's rules name the {@code spec} commands of the tool they came
 * from, and over MCP the same advice names the tools instead.
 */
final class Replies {

    private static final String[][] TOOL_WORDS = {
        { "spec decide", "requirement_decide" },
        { "spec reword", "requirement_reword" },
        { "spec unlink", "requirement_update with unlink=true and id" },
        { "spec draft --parent", "requirement_create with parent" },
        { "spec draft", "requirement_ask" },
        { "spec deliver", "deliver via the harness" },
        { "spec show", "get_requirement" },
        { "spec scenario add", "scenario_add" },
        { "spec validate", "validate_spec" },
        { "spec list", "list_requirements" },
        { "--interactive", "with the user in the loop" },
        { "--by user", "by=\"user\"" },
        { "--cascade", "cascade=true" },
        { "--title ...", "and the user's words" },
    };

    private Replies() {
    }

    /** {@code tree}, a JSON value, as the reply. */
    static CallToolResult json(Object tree) {
        return CallToolResult.builder().addTextContent(JsonText.pretty(tree)).isError(false).build();
    }

    /** {@code message} as a refusal. */
    static CallToolResult error(String message) {
        return CallToolResult.builder().addTextContent(message).isError(true).build();
    }

    /** {@code text} with each command it names replaced by the tool that does the same. */
    static String worded(String text) {
        String worded = text;
        for (String[] words : TOOL_WORDS) {
            worded = worded.replace(words[0], words[1]);
        }
        return worded;
    }
}
