package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import com.davidparry.factory.domain.agent.ToolId;

/**
 * Counts each execution of one pack tool. The model-facing method name stays the delegate's; the
 * count is the pack id, so {@code boardLast} counts as {@code board}.
 */
final class CountedToolCallback implements ToolCallback {

    private static final ThreadLocal<ToolCallLedger> CURRENT = new ThreadLocal<>();

    private final ToolCallback delegate;

    private final ToolId tool;

    CountedToolCallback(ToolCallback delegate, ToolId tool) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.tool = Objects.requireNonNull(tool, "tool");
    }

    /** Runs {@code work} so a direct {@link #call(String)} can see {@code ledger}. */
    static void withLedger(ToolCallLedger ledger, Runnable work) {
        ToolCallLedger previous = CURRENT.get();
        CURRENT.set(ledger);
        try {
            work.run();
        }
        finally {
            if (previous == null) {
                CURRENT.remove();
            }
            else {
                CURRENT.set(previous);
            }
        }
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return this.delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return this.delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return invoke(toolInput, null, CURRENT.get());
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        ToolCallLedger ledger = ledger(toolContext);
        if (ledger == null) {
            ledger = CURRENT.get();
        }
        return invoke(toolInput, toolContext, ledger);
    }

    private String invoke(String toolInput, ToolContext toolContext, ToolCallLedger ledger) {
        try {
            return toolContext == null ? this.delegate.call(toolInput) : this.delegate.call(toolInput, toolContext);
        }
        finally {
            if (ledger != null) {
                ledger.record(this.tool);
            }
        }
    }

    private static ToolCallLedger ledger(ToolContext toolContext) {
        if (toolContext == null) {
            return null;
        }
        Object found = toolContext.getContext().get(ToolCallLedger.KEY);
        return found instanceof ToolCallLedger ledger ? ledger : null;
    }
}
