package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HumanDeliveryTest {

    @Test
    void aDeliveryWithoutAnErrorHasAnEmptyOne() {
        assertThat(new HumanDelivery("ops-email", "request", "opened", "delivered", 1, null, 0L).error()).isEmpty();
        assertThat(new HumanDelivery("ops-email", "request", "opened", "failed", 3, "smtp-535", 0L).error())
                .isEqualTo("smtp-535");
    }
}
