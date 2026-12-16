package com.davidparry.factory.adapter.graph;

import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.RunHook;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Screens the requirements, every answer a person gave, every decision note and every application
 * survey the technical step recorded when a pass starts, after the run is recorded running. A refusal
 * escalates the run with the screen's reason before any node runs.
 */
final class ScreenHook implements RunHook {

    private final RunPass pass;

    ScreenHook(RunPass pass) {
        this.pass = Objects.requireNonNull(pass, "pass");
    }

    @Override
    public void onRunStart(ExecutionContext context) {
        Optional<ReasonCode> blocked = this.pass.screen();
        if (blocked.isPresent()) {
            this.pass.wiring().observer().guardrailViolated(blocked.get());
            throw new RunStop(RunPass.stopped(RunStatus.ESCALATED, blocked.get().code(), null));
        }
    }
}
