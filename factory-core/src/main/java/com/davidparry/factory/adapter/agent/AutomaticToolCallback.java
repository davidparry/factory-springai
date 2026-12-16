package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * A spec tool as an agent is given it. The server's {@code by} field says who accepts what a call
 * writes: {@code user} relays a person's approval of those exact words, and {@code automatic} lets
 * the server's deterministic review decide. An agent is not a person, so {@code by} is taken out of
 * the schema the model reads, and every call is made with {@code by: automatic}, whatever the model
 * sent. A tool whose schema has no {@code by} is passed through as it is, and so is input that is
 * not a JSON object, which the MCP client refuses before the server sees it.
 */
final class AutomaticToolCallback implements ToolCallback {

    static final String BY = "by";

    static final String AUTOMATIC = "automatic";

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final ToolCallback delegate;

    private final ToolDefinition definition;

    private final boolean pinned;

    AutomaticToolCallback(ToolCallback delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        ToolDefinition original = delegate.getToolDefinition();
        ObjectNode schema = object(original.inputSchema());
        this.pinned = schema != null && schema.path("properties").has(BY);
        if (this.pinned) {
            ((ObjectNode) schema.get("properties")).remove(BY);
            if (schema.get("required") instanceof ArrayNode required) {
                for (int index = required.size() - 1; index >= 0; index--) {
                    if (BY.equals(required.get(index).asString())) {
                        required.remove(index);
                    }
                }
            }
            this.definition = ToolDefinition.builder().name(original.name()).description(original.description())
                    .inputSchema(JSON.writeValueAsString(schema)).build();
        }
        else {
            this.definition = original;
        }
    }

    private static ObjectNode object(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JsonNode node = JSON.readTree(json);
            return node instanceof ObjectNode object ? object : null;
        }
        catch (RuntimeException ex) {
            return null;
        }
    }

    private String pin(String toolInput) {
        if (!this.pinned) {
            return toolInput;
        }
        ObjectNode arguments = object(toolInput == null || toolInput.isBlank() ? "{}" : toolInput);
        if (arguments == null) {
            return toolInput;
        }
        arguments.put(BY, AUTOMATIC);
        return JSON.writeValueAsString(arguments);
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return this.definition;
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return this.delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return this.delegate.call(pin(toolInput));
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        return this.delegate.call(pin(toolInput), toolContext);
    }
}
