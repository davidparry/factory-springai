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
    void theRunsCheckpointsAreNeverCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.PRIOR_QA, MemoryId.CHECKPOINTS), 20, 10))
                .withMessage("The checkpoints slice cannot be compacted");
    }

    @Test
    void theSessionDirectoryIsNeverCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.SESSIONS), 20, 10))
                .withMessage("The sessions slice cannot be compacted");
    }
}
