package com.davidparry.factory.adapter.agent;

import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The same spec tool with a smaller definition for the model: the spec server's input schemas
 * carry a long description on every property, and together they are most of a small model's
 * context before the requirements are even read. Property descriptions, schema boilerplate and
 * defaults are dropped, and the tool's own description is cut to its first sentence. The call
 * itself is the delegate's, untouched: the server still validates every argument. What is cut
 * includes the server's advice on its own arguments, such as that {@code by: user} records a
 * person's decision and is not for an agent's own judgment; {@link AutomaticToolCallback} takes
 * {@code by} out of what an agent sees and sends {@code automatic} on every call it makes.
 */
final class CompactToolCallback implements ToolCallback {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static final Set<String> DROPPED = Set.of("description", "$schema", "title", "examples", "default");

    /** Keys whose value maps names to schemas, such as an argument named {@code title}: the names stay. */
    private static final Set<String> NAMED = Set.of("properties", "patternProperties", "$defs", "definitions");

    private static final int DESCRIPTION_LIMIT = 200;

    private final ToolCallback delegate;

    private final ToolDefinition definition;

    CompactToolCallback(ToolCallback delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        ToolDefinition original = delegate.getToolDefinition();
        this.definition = ToolDefinition.builder().name(original.name())
                .description(shorten(original.description())).inputSchema(compact(original.inputSchema())).build();
    }

    /** The first sentence of {@code description}, capped, as the whole of it the model needs. */
    private static String shorten(String description) {
        if (description == null || description.isBlank()) {
            return "";
        }
        String flat = description.strip().replaceAll("\\s+", " ");
        int end = flat.length();
        for (String stop : new String[] { ". ", "\n" }) {
            int at = flat.indexOf(stop);
            if (at >= 0) {
                end = Math.min(end, at + 1);
            }
        }
        String first = flat.substring(0, end).strip();
        return first.length() <= DESCRIPTION_LIMIT ? first : first.substring(0, DESCRIPTION_LIMIT).strip();
    }

    /** {@code schema} without the keywords in {@link #DROPPED}, at every depth; unparseable is kept. */
    private static String compact(String schema) {
        if (schema == null || schema.isBlank()) {
            return schema;
        }
        try {
            JsonNode node = JSON.readTree(schema);
            strip(node);
            return JSON.writeValueAsString(node);
        }
        catch (RuntimeException ex) {
            return schema;
        }
    }

    private static void strip(JsonNode node) {
        if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            Iterator<Map.Entry<String, JsonNode>> fields = object.properties().iterator();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                if (DROPPED.contains(field.getKey())) {
                    fields.remove();
                }
                else if (NAMED.contains(field.getKey())) {
                    field.getValue().forEach(CompactToolCallback::strip);
                }
                else {
                    strip(field.getValue());
                }
            }
        }
        else if (node.isArray()) {
            node.forEach(CompactToolCallback::strip);
        }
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
        return this.delegate.call(toolInput);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        return this.delegate.call(toolInput, toolContext);
    }
}
