package com.davidparry.factory.adapter.pass;

import java.util.UUID;

import com.embabel.agent.core.Agent;
import com.embabel.agent.core.ProcessOptions;
import com.embabel.agent.spi.AgentProcessIdGenerator;

/**
 * Names each run's process after its work, which a run's tool-call context carries, so the process
 * repository, the snapshot store and every API find a run by the work id it was started with. A
 * process started without one gets a random id, as Embabel's default does.
 */
public final class WorkIdProcessIds implements AgentProcessIdGenerator {

    /** The tool-call context key that holds a run's work id. */
    public static final String WORK = "work";

    @Override
    public String createProcessId(Agent agent, ProcessOptions options) {
        Object work = options.getToolCallContext().get(WORK);
        return work != null ? work.toString() : UUID.randomUUID().toString();
    }
}
