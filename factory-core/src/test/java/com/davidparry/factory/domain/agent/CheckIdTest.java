package com.davidparry.factory.domain.agent;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CheckIdTest {

    @ParameterizedTest
    @ValueSource(strings = { "readiness-guard", "tool-contract", "a1" })
    void aCheckIsNamedByLowercaseWordsJoinedByDashes(String value) {
        assertThat(new CheckId(value)).hasToString(value);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "", "Readiness-Guard", "readiness guard", "-guard", "guard-", "readiness--guard" })
    void anyOtherNameIsRefused(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new CheckId(value))
                .withMessage("A check id is lowercase words joined by dashes, such as readiness-guard, not '%s'",
                        value);
    }
}
