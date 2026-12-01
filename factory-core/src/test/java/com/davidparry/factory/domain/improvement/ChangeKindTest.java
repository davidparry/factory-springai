package com.davidparry.factory.domain.improvement;

import java.util.Arrays;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ChangeKindTest {

    @Test
    void eachKindIsReadFromTheNameTheModelRepliesWith() {
        for (ChangeKind kind : ChangeKind.values()) {
            assertThat(ChangeKind.parse(" " + kind.code().toUpperCase(Locale.ROOT) + " ")).isEqualTo(kind);
        }
    }

    @Test
    void onlyAPackCodeOrConfigurationChangeCanBeOpenedAsAPullRequest() {
        assertThat(Arrays.stream(ChangeKind.values()).filter(ChangeKind::publishable))
                .containsExactlyInAnyOrder(ChangeKind.PACK, ChangeKind.CODE, ChangeKind.CONFIGURATION);
    }

    @Test
    void aMissingOrUnknownKindIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> ChangeKind.parse(null))
                .withMessageContaining("required");
        assertThatIllegalArgumentException().isThrownBy(() -> ChangeKind.parse("refactor"))
                .withMessageContaining("'refactor'");
    }
}
