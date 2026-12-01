package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * One tool the application can attach to an agent: a domain id and an object whose {@code @Tool}
 * methods the model may call. The agent factory turns those methods into callbacks with Spring AI's
 * {@code ToolCallbacks.from}, so {@code callback} cannot be a {@code ToolCallback} or a
 * {@code ToolCallbackProvider}, and its tool names must not clash with another bound tool's.
 */
public record NamedTool(ToolId id, Object callback) {

    public NamedTool {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(callback, "callback");
    }
}
