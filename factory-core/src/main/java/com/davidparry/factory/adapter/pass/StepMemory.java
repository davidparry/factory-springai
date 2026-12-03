package com.davidparry.factory.adapter.pass;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;

/** What a step's prompt is given from long-term memory, as its pack's {@code long-term} block asks. */
@FunctionalInterface
public interface StepMemory {

    /** {@code runner}, given what {@code pack} reads from the memory of the run on {@code context}. */
    PromptRunner remember(PromptRunner runner, AgentPack pack, OperationContext context);

    /** No long-term memory: every prompt runs as it is. */
    static StepMemory none() {
        return (runner, pack, context) -> runner;
    }
}
