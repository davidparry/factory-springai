package com.davidparry.factory.contract.fixture;

import org.springframework.ai.agent.ExecutionContext;

/** A module class that reaches into a run's engine instead of storing and sending what core gives it. */
public final class DrivesARun {

    public String describe(ExecutionContext context) {
        return String.valueOf(context);
    }
}
