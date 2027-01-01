package com.davidparry.factory.adapter.agent;

import java.util.List;
import java.util.function.Function;

import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.memory.NewEntry;

/**
 * What stands between an agent's guarded output and the board: it may ask the agent again, refuse
 * the output, or adjust it. It writes nothing to the board before the agent's own write, which is
 * made at the head read earlier, so what it has to record travels with that write.
 */
public interface OutputGate {

    /** Lets every output through as it is. */
    OutputGate OPEN = new OutputGate() {
    };

    /**
     * @param task the agent's user message
     * @param again asks the agent once more with the given message, and guards its answer
     */
    default <O> Passed<O> pass(AgentSpec<?, O> spec, String task, AgentSession session, O output,
            Function<String, O> again) {
        return new Passed<>(output, List.of());
    }

    /** The output kept, and what is recorded with it. */
    record Passed<O>(O output, List<NewEntry> records) {
    }
}
