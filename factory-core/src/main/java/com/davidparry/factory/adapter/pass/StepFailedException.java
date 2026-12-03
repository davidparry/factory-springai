package com.davidparry.factory.adapter.pass;

import java.util.Objects;

import com.embabel.agent.api.tool.ToolControlFlowSignal;

import com.davidparry.factory.domain.agent.StepFailure;

/**
 * A failure whose kind and reason the factory decided where it happened, rather than by reading an
 * exception afterwards: a tool past its call cap, an MCP call without its agent, or a provider
 * module that knows its own errors. It ends the model call, and the step's try fails with
 * {@link #failure()}. Embabel hands any other exception a tool throws back to the model as the
 * tool's reply, so this is a {@link ToolControlFlowSignal}, which its tool loop lets through.
 */
public final class StepFailedException extends RuntimeException implements ToolControlFlowSignal {

    private final transient StepFailure failure;

    public StepFailedException(StepFailure failure) {
        this(failure, null);
    }

    public StepFailedException(StepFailure failure, Throwable cause) {
        super(Objects.requireNonNull(failure, "failure").reason() + ": " + failure.detail(), cause);
        this.failure = failure;
    }

    public StepFailure failure() {
        return this.failure;
    }
}
