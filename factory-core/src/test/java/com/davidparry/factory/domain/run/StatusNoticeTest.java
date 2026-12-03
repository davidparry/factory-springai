package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

class StatusNoticeTest {

    @Test
    void aRequestPrintsWithoutItsLink() {
        StatusNotice.Request request = new StatusNotice.Request("HR-1", "review", "design.components", 1_000L,
                "https://factory.example/human/HR-1#secret");

        assertThat(request.toString())
                .isEqualTo("Request[id=HR-1, kind=review, step=design.components, expiresAtMillis=1000]")
                .doesNotContain("secret");
    }

    @Test
    void theListenerWithoutAStoreHearsADecisionAndKeepsNothing() {
        assertThatNoException().isThrownBy(
                () -> ScreenListener.none().heard(new ScreenDecision(false, "allowed", "[]", "Must charge in EUR.", "{}")));
    }
}
