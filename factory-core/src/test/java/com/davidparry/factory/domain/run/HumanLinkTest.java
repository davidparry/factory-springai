package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class HumanLinkTest {

    @Test
    void aLinkNeedsAnIssueTime() {
        assertThat(new HumanLink("request-1", "hash-1", 0).issuedAtMillis()).isZero();
        assertThatIllegalArgumentException().isThrownBy(() -> new HumanLink("request-1", "hash-1", -1))
                .withMessage("A link needs an issue time");
    }
}
