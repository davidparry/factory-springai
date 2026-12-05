package com.davidparry.factory.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PromptUsageTest {

    @Test
    void theTotalIsEveryTokenTheModelRead() {
        assertThat(new PromptUsage(100, 2000, 300, 40).total()).isEqualTo(2440);
        assertThat(PromptUsage.uncached(512)).isEqualTo(new PromptUsage(512, 0, 0, 0));
        assertThat(PromptUsage.NONE.total()).isZero();
    }

    @Test
    void callsAddUpPartByPart() {
        assertThat(new PromptUsage(1, 2, 3, 4).plus(new PromptUsage(10, 20, 30, 40)))
                .isEqualTo(new PromptUsage(11, 22, 33, 44));
    }

    @Test
    void refusesANegativePart() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PromptUsage(0, -1, 0, 0))
                .withMessageContaining("cacheRead=-1");
        assertThatIllegalArgumentException().isThrownBy(() -> new PromptUsage(-1, 0, 0, 0))
                .withMessageContaining("uncached=-1");
        assertThatIllegalArgumentException().isThrownBy(() -> new PromptUsage(0, 0, -1, 0))
                .withMessageContaining("cacheWrite=-1");
        assertThatIllegalArgumentException().isThrownBy(() -> new PromptUsage(0, 0, 0, -1))
                .withMessageContaining("cacheWriteLong=-1");
    }
}
