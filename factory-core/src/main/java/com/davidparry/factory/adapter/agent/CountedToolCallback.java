package com.davidparry.factory.adapter.agent;

import java.util.Objects;
import java.util.function.Consumer;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.ToolId;

/**
 * Counts each execution of one pack tool, and refuses a call past the pack's maximum for it. The
 * model-facing method name stays the delegate's; the count is the pack id, so {@code boardLast}
 * counts as {@code board}. A refused call does not run the tool and is not counted as a run: the
 * model reads why as the tool's result, so it can answer with what it has, and {@code refusals}
 * hears the tool. The count, and so the maximum, is per model call, on the call's ledger.
 */
final class CountedToolCallback implements ToolCallback {

    private static final ThreadLocal<ToolCallLedger> CURRENT = new ThreadLocal<>();

    private final ToolCallback delegate;

    private final ToolId tool;

    private final int maximum;

    private final Consumer<ToolId> refusals;

    /** {@code maximum} is how many times the tool may run in one model call, 0 for no limit. */
    CountedToolCallback(ToolCallback delegate, ToolId tool, int maximum, Consumer<ToolId> refusals) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.tool = Objects.requireNonNull(tool, "tool");
        this.maximum = maximum;
        this.refusals = Objects.requireNonNull(refusals, "refusals");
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
        if (ledger != null && this.maximum > 0 && ledger.count(this.tool) >= this.maximum) {
            this.refusals.accept(this.tool);
            return "%s: %s may run at most %d times in this call, and it has. Answer with what it returned."
                    .formatted(ReasonCode.TOOL_MAX.code(), this.tool, this.maximum);
        }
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
