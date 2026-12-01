package com.davidparry.factory.adapter.human;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNoException;

class NoticeListenerTest {

    @Test
    void theListenerThatHearsNothingTakesEveryResult() {
        assertThatNoException().isThrownBy(() -> {
            NoticeListener.none().notice("slack", "delivered", "none");
            NoticeListener.none().notice("teams", "failed", "http-404");
        });
    }
}
