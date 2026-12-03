package com.davidparry.factory.adapter.pass;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class LongTermReferenceTest {

    @Test
    void aBlockThatNamesOnlyItsTopicGetsTheDefaults() {
        LongTermReference reference = new LongTermReference(" the billing domain ", null, null, null, null);

        assertThat(reference).isEqualTo(new LongTermReference("the billing domain", 0.5, null, 5, false));
    }

    @Test
    void aBlockKeepsWhatItSets() {
        assertThat(new LongTermReference("billing", 0.0, 1.0, 0, true))
                .isEqualTo(new LongTermReference("billing", 0.0, 1.0, 0, true));
        assertThat(new LongTermReference("billing", 1.0, 0.0, 2, false).searchTool()).isFalse();
    }

    @Test
    void aBlockNeedsATopicAndLimitsInRange() {
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference(null, null, null, null, null))
                .withMessage("A long-term block needs a topic");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference(" ", null, null, null, null))
                .withMessage("A long-term block needs a topic");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference("billing", -0.1, null, null, null))
                .withMessage("min-confidence is in [0, 1], not -0.1");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference("billing", 1.1, null, null, null))
                .withMessage("min-confidence is in [0, 1], not 1.1");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference("billing", null, -0.1, null, null))
                .withMessage("min-importance is in [0, 1], not -0.1");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference("billing", null, 1.1, null, null))
                .withMessage("min-importance is in [0, 1], not 1.1");
        assertThatIllegalArgumentException().isThrownBy(() -> new LongTermReference("billing", null, null, -1, null))
                .withMessage("eager is a count, not -1");
    }
}
