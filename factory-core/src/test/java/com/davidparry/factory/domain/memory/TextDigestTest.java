package com.davidparry.factory.domain.memory;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class TextDigestTest {

    @Test
    void aTextAndItsUtf8BytesHaveTheSameSha256InLowercaseHex() {
        assertThat(TextDigest.sha256("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
                .isEqualTo(TextDigest.sha256("abc".getBytes(StandardCharsets.UTF_8)));
        assertThat(TextDigest.sha256("é")).isEqualTo(TextDigest.sha256(new byte[] { (byte) 0xC3, (byte) 0xA9 }));
    }

    @Test
    void aDigestThisJvmLacksIsAnIllegalState() {
        assertThatIllegalStateException().isThrownBy(() -> TextDigest.digest("no-such-digest", new byte[0]))
                .withMessage("This JVM has no no-such-digest");
    }
}
