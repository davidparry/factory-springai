package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

class AgentSessionTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    @Test
    void aSessionWithoutABudgetOrContextsIsUnlimitedAndDrawsOnNone() {
        AgentSession session = new AgentSession(WORK, null, null, null);

        assertThat(session.budget().limited()).isFalse();
        assertThat(session.contexts()).isEmpty();
    }

    @Test
    void eachWitherReplacesOnlyItsOwnPart() {
        AttemptContext attempt = AttemptContext.first(new StepKey("readiness#1"));
        List<ContextId> contexts = List.of(new ContextId("product:billing"));

        AgentSession session = new AgentSession(WORK).withAttempt(attempt).withContexts(contexts)
                .withBudget(RunBudget.of(100));

        assertThat(session.workId()).isEqualTo(WORK);
        assertThat(session.attempt()).isEqualTo(attempt);
        assertThat(session.contexts()).isEqualTo(contexts);
        assertThat(session.budget().remaining()).isEqualTo(100);
    }
}
