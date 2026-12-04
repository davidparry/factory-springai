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
    void disabledHasNoSlices() {
        assertThat(CompactSettings.disabled().slices()).isEmpty();
    }

    @Test
    void theRunsCheckpointsAreNeverCompacted() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new CompactSettings(List.of(MemoryId.PRIOR_QA, MemoryId.CHECKPOINTS), 20, 10))
                .withMessage("The checkpoints slice cannot be compacted");
    }
}
