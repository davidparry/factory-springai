package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ReadPriority;

import static org.assertj.core.api.Assertions.assertThat;

class MemorySelectionRequestTest {

    @Test
    void showsTheTaskTheRoomAndOneLinePerCandidate() {
        MemorySelectionRequest request = new MemorySelectionRequest(AgentId.READINESS, "Decide on billing.",
                List.of(new ContextCandidate("e3", "prior-qa", "Q: currency?\nA: EUR, and a long explanation",
                        ReadPriority.PREFERRED, 3, 42)),
                500);

        assertThat(request.render()).isEqualTo("""
                Agent: readiness
                Room: 500 tokens

                Task:
                Decide on billing.

                Candidates (id | section | tokens | first line):
                - e3 | prior-qa | 42 | Q: currency?
                """);
    }

    @Test
    void aLongTaskIsCutSoTheSelectionCallStaysSmall() {
        String task = "x".repeat(MemorySelectionRequest.TASK_LIMIT + 500);

        String rendered = new MemorySelectionRequest(AgentId.READINESS, task, List.of(), 10).render();

        assertThat(rendered).contains("[task cut to its first " + MemorySelectionRequest.TASK_LIMIT + " characters]")
                .doesNotContain("x".repeat(MemorySelectionRequest.TASK_LIMIT + 1));
    }
}
