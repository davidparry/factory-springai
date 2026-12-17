package com.davidparry.factory.domain.memory;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CompactSettingsTest {

    @Test
    void keepTokensCannotExceedAfterTokens() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.PRIOR_QA), 10, 20));
    }

    @Test
    void bothLimitsAreAtLeastOneToken() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.PRIOR_QA), 0, 0))
                .withMessage("Compaction needs 1 <= keep-tokens <= after-tokens, not after=0 keep=0");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.PRIOR_QA), 10, 0))
                .withMessage("Compaction needs 1 <= keep-tokens <= after-tokens, not after=10 keep=0");
    }

    @Test
    void disabledHasNoSlices() {
        assertThat(CompactSettings.disabled().slices()).isEmpty();
        assertThat(new CompactSettings(null, 10, 5).slices()).isEmpty();
    }

    @Test
    void theDefaultsCompactTheAdvisoryAnswersOnly() {
        assertThat(CompactSettings.defaults().slices()).containsExactly(MemoryId.PRIOR_QA);
    }

    @Test
    void theRunsCheckpointsAreNeverCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.PRIOR_QA, MemoryId.CHECKPOINTS), 20, 10))
                .withMessage("The checkpoints slice cannot be compacted: it holds execution control, and only"
                        + " advisory slices can be");
    }

    @Test
    void theSessionDirectoryIsNeverCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.SESSIONS), 20, 10))
                .withMessageStartingWith("The sessions slice cannot be compacted");
    }

    /** E2: a run resumes and routes from its attempts, so a summary in their place would lose the run. */
    @Test
    void theAttemptsARunResumesFromAreNeverCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.ATTEMPTS), 20, 10))
                .withMessage("The attempts slice cannot be compacted: it holds execution control, and only"
                        + " advisory slices can be");
    }

    @Test
    void noSliceButAnAdvisoryOneIsCompacted() {
        for (MemoryId slice : ProtectedSlices.listed()) {
            if (!ProtectedSlices.projectable(slice)) {
                assertThatIllegalArgumentException().as(slice.value())
                        .isThrownBy(() -> new CompactSettings(List.of(slice), 20, 10));
            }
        }
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.REQUIREMENTS), 20, 10))
                .withMessage("The requirements slice cannot be compacted: it holds required task evidence, and"
                        + " only advisory slices can be");
    }

    @Test
    void aSliceNoOneListedIsNotCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(new MemoryId("team-notes")), 20, 10))
                .withMessageContaining("required task evidence");
    }
}
