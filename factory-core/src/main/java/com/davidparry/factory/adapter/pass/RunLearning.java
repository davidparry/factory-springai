package com.davidparry.factory.adapter.pass;

import com.embabel.agent.core.AgentProcess;

/** What a run that completed leaves in long-term memory. */
@FunctionalInterface
public interface RunLearning {

    /** Leaves what {@code process} learned in the contexts it ran on. */
    void learned(AgentProcess process);

    /** No long-term memory: a run leaves nothing. */
    static RunLearning none() {
        return process -> {
        };
    }
}
