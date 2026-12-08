package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/**
 * The same tool, named for the repository it belongs to, so two checkouts can both expose
 * {@code list_requirements} on one catalog pass.
 */
final class PrefixedToolCallback implements ToolCallback {

    private final ToolCallback delegate;

    private final ToolDefinition definition;

    PrefixedToolCallback(String repository, ToolCallback delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        ToolDefinition original = delegate.getToolDefinition();
        this.definition = ToolDefinition.builder().name(repository + "_" + original.name())
                .description(original.description() + " Repository " + repository + ".")
                .inputSchema(original.inputSchema()).build();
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
