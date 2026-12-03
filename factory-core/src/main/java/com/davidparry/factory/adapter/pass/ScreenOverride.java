package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;
import com.embabel.common.ai.decision.DecisionService;

import com.davidparry.factory.adapter.screen.InputScreen;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.Runs;

/**
 * Lets a named reviewer overrule the texts on one work that the {@link InputScreen} still refuses,
 * then runs one pass. The allowance lives in this process, as the screen's verdict cache does. A
 * run escalated by the screen starts over from its blackboard when those texts are allowed. Any
 * other final status stays as it was recorded. Rewriting or deleting a memory context is what stops
 * a stored answer from reaching a later run.
 */
public final class ScreenOverride {

    private final AgentPlatform platform;

    private final InputScreen screen;

    private final Supplier<DecisionService> decider;

    private final Runs runs;

    /** {@code decider} gives the decision service the screen asks outside a run's actions. */
    public ScreenOverride(AgentPlatform platform, InputScreen screen, Supplier<DecisionService> decider, Runs runs) {
        this.platform = Objects.requireNonNull(platform, "platform");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.decider = Objects.requireNonNull(decider, "decider");
        this.runs = Objects.requireNonNull(runs, "runs");
    }

    /**
     * Allows every requirements text, answer and decision note on {@code work} that the screen still
     * refuses, then runs one pass. {@code reviewer} is the person who overruled it.
     */
    public RunResult allow(WorkId work, String reviewer) {
        Objects.requireNonNull(work, "work");
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("A reviewer needs a name");
        }
        AgentProcess process = this.platform.getAgentProcess(work.value());
        if (process == null) {
            throw new IllegalArgumentException("No run " + work.value());
        }
        for (String text : PassSteps.texts(process)) {
            if (this.screen.inspect(text, this.decider).isPresent()) {
                this.screen.allow(text);
            }
        }
        return this.runs.start(new RunRequest(work, List.of()), null);
    }
}
