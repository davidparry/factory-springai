package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;

import static org.assertj.core.api.Assertions.assertThat;

class ContextRequestTest {

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    @Test
    void aRequestWithoutReadsOrExtraCandidatesHasNone() {
        ContextRequest request = new ContextRequest(AgentId.READINESS, "task", null, this.memory, new WorkId("w"),
                ContextBudget.unbounded(), null, false, null, null, null);

        assertThat(request.reads()).isEmpty();
        assertThat(request.extra()).isEmpty();
        assertThat(request.closing()).isEqualTo("task");
    }

    @Test
    void aBlankRetryNoteIsNoneAndANoteClosesThePromptTrimmed() {
        ContextRequest request = ContextRequest.of(AgentId.READINESS, "task", List.of(), this.memory, new WorkId("w"),
                ContextBudget.unbounded());

        assertThat(request.withRetryNote(null).retryNote()).isNull();
        assertThat(request.withRetryNote(" ").retryNote()).isNull();
        assertThat(request.withRetryNote("  cite a requirement  ").closing())
                .isEqualTo("task" + ContextRequest.RETRY_HEADING + "cite a requirement");
    }
}
