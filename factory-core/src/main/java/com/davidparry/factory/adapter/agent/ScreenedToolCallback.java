package com.davidparry.factory.adapter.agent;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.run.PromptScreen;

/**
 * Screens one tool's result before the model reads it, with the screen that reads the requirements:
 * a result can carry text a repository, an MCP server or a board entry was given, and that text
 * must not steer the agent. A result the screen refuses as an injection or a harmful request, or
 * could not judge, is withheld: the model reads why as the tool's result, so it can answer without
 * it, and {@code refusals} hears the reason. A tool's result is not a requirement, so one the
 * screen finds off-task reaches the model.
 */
final class ScreenedToolCallback implements ToolCallback {

    /** The screen's reasons that withhold a result. */
    static final Set<ReasonCode> WITHHELD = EnumSet.of(ReasonCode.PROMPT_INJECTION, ReasonCode.HARMFUL_REQUEST,
            ReasonCode.SCREEN_UNAVAILABLE);

    private final ToolCallback delegate;

    private final PromptScreen screen;

    private final Consumer<ReasonCode> refusals;

    ScreenedToolCallback(ToolCallback delegate, PromptScreen screen, Consumer<ReasonCode> refusals) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.refusals = Objects.requireNonNull(refusals, "refusals");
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
        return screened(this.delegate.call(toolInput));
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        if (toolContext == null) {
            return call(toolInput);
        }
        String result = screened(this.delegate.call(toolInput, toolContext));
        if (toolContext.getContext().get(McpCallLedger.KEY) instanceof McpCallLedger ledger
                && ledger.report() != null) {
            ledger.report().toolCall(this.delegate.getToolDefinition().name(), toolInput, result);
        }
        return result;
    }

    private String screened(String result) {
        Optional<ReasonCode> reason = this.screen.inspect(result).filter(WITHHELD::contains);
        if (reason.isEmpty()) {
            return result;
        }
        this.refusals.accept(reason.get());
        return "%s: the screen withheld what %s returned. Answer without it."
                .formatted(reason.get().code(), this.delegate.getToolDefinition().name());
    }
}
