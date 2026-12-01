package com.davidparry.factory.adapter.agent;

import java.util.Objects;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * Cuts a tool's result to the budget's tool-result cap before the model sees it, so one large
 * result cannot push the rest of the conversation out of the window.
 */
final class CappedToolCallback implements ToolCallback {

    private final ToolCallback delegate;

    private final TokenEstimator estimator;

    private final int maxTokens;

    CappedToolCallback(ToolCallback delegate, TokenEstimator estimator, int maxTokens) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.estimator = Objects.requireNonNull(estimator, "estimator");
        this.maxTokens = maxTokens;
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
        return recorded(toolInput, this.delegate.call(toolInput));
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        return recorded(toolInput, this.delegate.call(toolInput, toolContext));
    }

    private String recorded(String toolInput, String raw) {
        String capped = cap(raw);
        Replay.tool(this.delegate.getToolDefinition().name(), toolInput, raw, capped);
        return capped;
    }

    String cap(String result) {
        if (result == null) {
            return null;
        }
        int tokens = this.estimator.estimate(result);
        if (tokens <= this.maxTokens) {
            return result;
        }
        int keep = (int) ((long) result.length() * this.maxTokens / tokens);
        String cut = result.substring(0, keep);
        while (keep > 0 && this.estimator.estimate(cut) > this.maxTokens) {
            keep = keep * 9 / 10;
            cut = result.substring(0, keep);
        }
        return cut + "\n[Tool result cut to %d of about %d tokens.]".formatted(this.maxTokens, tokens);
    }
}
