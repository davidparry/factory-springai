package com.davidparry.factory.domain.agent;

import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TryLimitTest {

    @Test
    void aTryLimitNeedsARuleAndATry() {
        assertThatIllegalArgumentException().isThrownBy(() -> new TryLimit(0, 3, Set.of("semantic")))
                .withMessage("A try limit needs a rule and at least one try");
        assertThatIllegalArgumentException().isThrownBy(() -> new TryLimit(1, 0, Set.of("semantic")))
                .withMessage("A try limit needs a rule and at least one try");
    }
}
