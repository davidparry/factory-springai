package com.davidparry.factory.domain.longterm;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class LongTermSettingsTest {

    @Test
    void sharesLieBetweenZeroAndOne() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LongTermSettings(1.2, 0.2, 0.05, 0.8, 0.5, 5, 0.6, 3))
                .withMessage("admission-floor lies in [0, 1], not 1.2");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LongTermSettings(0.3, 0.2, 0.05, 0.8, 0.5, 5, Double.NaN, 3))
                .withMessageContaining("similar-question");
    }

    @Test
    void decaySearchesAndConsolidationNeedSensibleValues() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LongTermSettings(0.3, 0.2, -0.1, 0.8, 0.5, 5, 0.6, 3))
                .withMessageContaining("decision-decay");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LongTermSettings(0.3, 0.2, 0.05, 0.8, 0.5, 0, 0.6, 3))
                .withMessageContaining("at least one proposition");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new LongTermSettings(0.3, 0.2, 0.05, 0.8, 0.5, 5, 0.6, 0))
                .withMessageContaining("Consolidation");
    }
}
