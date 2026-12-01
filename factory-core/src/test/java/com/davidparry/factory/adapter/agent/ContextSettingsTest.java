package com.davidparry.factory.adapter.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextSettingsTest {

    @Test
    void limitsAreNotNegativeAndAToolResultHasRoom() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextSettings(0, 2, 256, 0.5, 256))
                .withMessageContaining("tool-result-max-tokens must be positive");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextSettings(1000, -1, 256, 0.5, 256));
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextSettings(1000, 2, -1, 0.5, 256));
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextSettings(1000, 2, 256, 0.5, -1));
    }

    @Test
    void theTruncationRatioLiesStrictlyBetweenZeroAndOne() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextSettings(1000, 2, 256, 0, 256))
                .withMessageContaining("truncation-ratio");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextSettings(1000, 2, 256, 1, 256));
    }
}
