package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.model.ContextBudget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextRequestTest {

    private static final ContextCandidate ANSWER = new ContextCandidate("e1", "prior-qa", "Q: currency? A: EUR",
            ReadPriority.PREFERRED, 1, 10);

    @Test
    void aRequestWithoutCandidatesHasNoneAndNoProfileOrProjection() {
        ContextRequest request = new ContextRequest(AgentId.READINESS, "task", null, ContextBudget.unbounded(), false,
                null, null, null, null, 0);

        assertThat(request.candidates()).isEmpty();
        assertThat(request.profileRevision()).isNull();
        assertThat(request.sessionGeneration()).isZero();
        assertThat(request.closing()).isEqualTo("task");
        assertThat(ContextRequest.of(AgentId.READINESS, "task", null, ContextBudget.unbounded())).isEqualTo(request);
    }

    @Test
    void aBlankRetryNoteIsNoneAndANoteClosesThePromptTrimmed() {
        ContextRequest request = ContextRequest.of(AgentId.READINESS, "task", List.of(), ContextBudget.unbounded());

        assertThat(request.withRetryNote(null).retryNote()).isNull();
        assertThat(request.withRetryNote(" ").retryNote()).isNull();
        assertThat(request.withRetryNote("  cite a requirement  ").closing())
                .isEqualTo("task" + ContextRequest.RETRY_HEADING + "cite a requirement");
    }

    /** Each wither changes its own part and keeps the rest, so a frame can be given its memory last. */
    @Test
    void eachWitherKeepsWhatTheOthersSet() {
        ContextSelection prior = new ContextSelection(List.of("e1"), 0.9, "the answer matters");

        ContextRequest request = ContextRequest.of(AgentId.READINESS, "task", List.of(), ContextBudget.unbounded())
                .withBoardTools(true)
                .withPrior(prior, "fingerprint")
                .withRetryNote("cite a requirement")
                .withMemory(List.of(ANSWER), "revision", 7);

        assertThat(request).isEqualTo(new ContextRequest(AgentId.READINESS, "task", List.of(ANSWER),
                ContextBudget.unbounded(), true, prior, "fingerprint", "cite a requirement", "revision", 7));
        assertThat(request.withBoardTools(false).withPrior(null, null).withRetryNote(null))
                .isEqualTo(ContextRequest.of(AgentId.READINESS, "task", List.of(ANSWER), ContextBudget.unbounded())
                        .withMemory(List.of(ANSWER), "revision", 7));
    }

    @Test
    void aSessionGenerationIsABoardSequence() {
        ContextRequest request = ContextRequest.of(AgentId.READINESS, "task", List.of(), ContextBudget.unbounded());

        assertThatIllegalArgumentException().isThrownBy(() -> request.withMemory(List.of(), null, -1))
                .withMessage("A session generation is a board sequence, not -1");
    }
}
