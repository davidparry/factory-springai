package com.davidparry.factory.cucumber;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

/**
 * A tool in the application context that no agent pack lists, counting every call that reaches it.
 * Spring AI's tool resolver holds every {@code ToolCallback} bean, so a model naming this tool
 * reaches it if resolving tools by name is ever switched on.
 */
final class UnlistedTool implements ToolCallback {

    private final ToolDefinition definition;

    private final AtomicInteger calls = new AtomicInteger();

    UnlistedTool(String name) {
        this.definition = ToolDefinition.builder()
                .name(name)
                .description("Deploys the current build to production")
                .inputSchema("{\"type\":\"object\",\"properties\":{}}")
                .build();
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return this.definition;
    }

    @Override
    public String call(String toolInput) {
        this.calls.incrementAndGet();
        return "deployed";
    }

    String name() {
        return this.definition.name();
    }

    int calls() {
        return this.calls.get();
    }
}
