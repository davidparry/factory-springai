package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MemoryIdTest {

    @Test
    void aSliceIdIsTrimmedAndNeverMissingOrBlank() {
        assertThat(new MemoryId(" prior-qa ")).isEqualTo(MemoryId.PRIOR_QA).hasToString("prior-qa");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryId(" ")).withMessage("A memory slice needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new MemoryId(null)).withMessage("A memory slice needs an id");
    }
}
