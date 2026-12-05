package com.davidparry.factory.adapter.human;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class WebhookInboxTest {

    private static final byte[] KEY = "0123456789abcdef".getBytes(StandardCharsets.UTF_8);

    @Test
    void aSignatureIsTheBase64HmacSha256OfIdTimestampAndBody() {
        assertThat(WebhookInbox.sign(KEY, "msg_1", "1700000000", "{}"))
                .isEqualTo(WebhookInbox.sign("HmacSHA256", KEY, "msg_1", "1700000000", "{}"))
                .isNotEqualTo(WebhookInbox.sign(KEY, "msg_1", "1700000001", "{}"))
                .hasSize(44);
    }

    @Test
    void anAlgorithmThisJvmLacksIsAnIllegalState() {
        assertThatIllegalStateException()
                .isThrownBy(() -> WebhookInbox.sign("HmacNope", KEY, "msg_1", "1700000000", "{}"))
                .withMessage("This JVM cannot sign with HmacNope");
    }
}
