package com.davidparry.factory.testsupport;

import java.util.UUID;

import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.memory.WorkId;

/** Sessions for agents run outside a run. */
public final class Sessions {

    private Sessions() {
    }

    /** On a work of its own, so nothing the agent writes reaches another test's board. */
    public static AgentSession fresh() {
        return new AgentSession(new WorkId("test-" + UUID.randomUUID()));
    }
}
