package com.davidparry.factory.domain.improvement;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class VerdictTest {

    @Test
    void eachVerdictIsReadFromTheNameTheModelRepliesWith() {
        for (Verdict verdict : Verdict.values()) {
            assertThat(Verdict.parse(" " + verdict.code().toUpperCase(Locale.ROOT) + " ")).isEqualTo(verdict);
        }
    }

    @Test
    void aMissingOrUnknownVerdictIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> Verdict.parse(null))
                .withMessageContaining("required");
        assertThatIllegalArgumentException().isThrownBy(() -> Verdict.parse("maybe"))
                .withMessageContaining("'maybe'");
    }
}
