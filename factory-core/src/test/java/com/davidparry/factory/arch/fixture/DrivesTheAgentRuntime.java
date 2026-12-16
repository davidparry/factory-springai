package com.davidparry.factory.arch.fixture;

import org.springframework.ai.agent.ExecutionContext;

/** A class outside the graph adapter that reaches into Spring AI Agent's run. */
public final class DrivesTheAgentRuntime {

    public String describe(ExecutionContext context) {
        return String.valueOf(context);
    }
}
