package com.davidparry.factory.adapter.graph;

import java.util.Objects;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.RunHook;

import com.davidparry.factory.domain.run.RunStatus;

/**
 * Keeps the run's status through a pass on the graph: running when the pass starts or resumes,
 * completed when the graph ends, and waiting when a wait node interrupts it, at the stop the pass
 * holds: the one the nodes before the wait kept, or the one the wait read from the board when the run
 * waits there again. A run that fails is recorded by {@link GraphRunDriver}, since what a failure
 * callback throws is dropped.
 */
final class RunLifecycleHook implements RunHook {

    private final RunPass pass;

    RunLifecycleHook(RunPass pass) {
        this.pass = Objects.requireNonNull(pass, "pass");
    }

    @Override
    public void onRunStart(ExecutionContext context) {
        this.pass.started();
    }

    @Override
    public void onRunCompletion(Object output, ExecutionContext context) {
        this.pass.finish(RunPass.stopped(RunStatus.COMPLETED, null, null));
    }

    @Override
    public void onRunInterruption(InteractionRequiredException interruption, ExecutionContext context) {
        this.pass.finish(this.pass.held());
    }
}
