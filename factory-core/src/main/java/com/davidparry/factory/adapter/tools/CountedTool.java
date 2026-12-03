package com.davidparry.factory.adapter.tools;

import java.util.Objects;

import com.embabel.agent.api.tool.DelegatingTool;
import com.embabel.agent.api.tool.Tool;
import com.embabel.agent.api.tool.ToolCallContext;

/**
 * One tool as a step's model sees it: each call is counted under the tool's pack id, so
 * {@code boardLast} counts as {@code board}, and its result is cut to the result cap before the
 * model reads it, so one large result cannot push the rest of the conversation out of the window.
 */
public final class CountedTool implements DelegatingTool {

    private final Tool delegate;

    private final String id;

    private final ToolCalls calls;

    private final int maxResultTokens;

    private final ToolTrace trace;

    public CountedTool(Tool delegate, String id, ToolCalls calls, int maxResultTokens) {
        this(delegate, id, calls, maxResultTokens, ToolTrace.none());
    }

    public CountedTool(Tool delegate, String id, ToolCalls calls, int maxResultTokens, ToolTrace trace) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.id = Objects.requireNonNull(id, "id");
        this.calls = Objects.requireNonNull(calls, "calls");
        if (maxResultTokens < 1) {
            throw new IllegalArgumentException("A tool result's cap must be at least 1 token");
        }
        this.maxResultTokens = maxResultTokens;
        this.trace = Objects.requireNonNull(trace, "trace");
    }

    @Override
    public Tool getDelegate() {
        return this.delegate;
    }

    @Override
    public Definition getDefinition() {
        return this.delegate.getDefinition();
    }

    @Override
    public Metadata getMetadata() {
        return this.delegate.getMetadata();
    }

    @Override
    public Result call(String input) {
        return call(input, ToolCallContext.EMPTY);
    }

    @Override
    public Result call(String input, ToolCallContext context) {
        this.calls.record(this.id);
        Result result = this.delegate.call(input, context);
        Result shown = switch (result) {
            case Result.Text text -> Result.text(cap(text.getContent(), this.maxResultTokens));
            case Result.WithArtifact artifact -> Result.withArtifact(cap(artifact.getContent(), this.maxResultTokens),
                    artifact.getArtifact());
            default -> result;
        };
        this.trace.called(FactoryMcpMeta.text(context.get(FactoryMcpMeta.AGENT)), getDefinition().getName(), input,
                text(result), text(shown));
        return shown;
    }

    private static String text(Result result) {
        return switch (result) {
            case Result.Text text -> text.getContent();
            case Result.WithArtifact artifact -> artifact.getContent();
            case Result.Error error -> "error: " + error.getMessage();
            default -> String.valueOf(result);
        };
    }

    /** {@code result} cut to about {@code maxTokens} tokens, at four characters a token, with a note when cut. */
    static String cap(String result, int maxTokens) {
        if (result == null) {
            return null;
        }
        int tokens = (result.length() + 3) / 4;
        if (tokens <= maxTokens) {
            return result;
        }
        return result.substring(0, maxTokens * 4)
                + "\n[Tool result cut to %d of about %d tokens.]".formatted(maxTokens, tokens);
    }
}
