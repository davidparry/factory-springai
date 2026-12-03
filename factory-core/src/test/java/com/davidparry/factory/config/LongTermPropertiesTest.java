package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class LongTermPropertiesTest {

    @Test
    void nothingSetGivesTheDefaults() {
        assertThat(new LongTermProperties(null, null, null, null, null, null))
                .isEqualTo(new LongTermProperties(0.8, 0.5, 0.05, 0.2, 10, 5));
    }

    @Test
    void aWeightIsInTheUnitRangeAndACountIsAtLeastOne() {
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermProperties(1.5, null, null, null, null, null))
                .withMessage("factory.memory.long-term.answer-importance is in [0, 1], not 1.5");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermProperties(null, null, -0.1, null, null, null))
                .withMessage("factory.memory.long-term.decision-decay is in [0, 1], not -0.1");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermProperties(null, null, null, null, 0, null))
                .withMessage("factory.memory.long-term.consolidate-after is at least 1, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermProperties(null, null, null, null, null, -2))
                .withMessage("factory.memory.long-term.search-limit is at least 1, not -2");
    }
}
