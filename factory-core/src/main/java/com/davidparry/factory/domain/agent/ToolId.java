package com.davidparry.factory.domain.agent;

/**
 * Name of a tool an agent is allowed to call.
 *
 * <p>The domain names tools; the adapter binds those names to Spring AI callbacks, so an agent sees
 * only the pack tools on its spec. Tools an MCP server offers are not named here: every agent gets
 * all of them.
 */
public record ToolId(String value) {

    public ToolId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A tool needs an id");
        }
        value = value.trim();
    }

    @Override
    public String toString() {
        return this.value;
    }
}
