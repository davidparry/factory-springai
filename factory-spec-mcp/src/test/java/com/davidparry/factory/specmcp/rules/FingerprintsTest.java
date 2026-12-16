package com.davidparry.factory.specmcp.rules;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FingerprintsTest {

    @Test
    void spacingDoesNotChangeAFingerprintButWordsDo() {
        assertThat(Fingerprints.of("Pay  by\u00A0card ")).isEqualTo(Fingerprints.of("Pay by card")).hasSize(16);
        assertThat(Fingerprints.wording("Pay", "", List.of("a"))).isNotEqualTo(Fingerprints.wording("Pay", "", List.of("b")));
    }

    @Test
    void aJvmWithoutTheDigestCannotFingerprint() {
        assertThatThrownBy(() -> Fingerprints.digest("nope")).isInstanceOf(IllegalStateException.class)
            .hasMessage("This JVM has no nope");
    }
}
