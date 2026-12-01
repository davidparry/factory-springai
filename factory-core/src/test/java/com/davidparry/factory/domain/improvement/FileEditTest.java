package com.davidparry.factory.domain.improvement;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class FileEditTest {

    @Test
    void anEditNeedsAPathAndMayEmptyTheFile() {
        assertThatIllegalArgumentException().isThrownBy(() -> new FileEdit(" ", "narrower"))
                .withMessageContaining("needs a path");
        assertThat(new FileEdit("agents/readiness/system.md", "").content()).isEmpty();
    }
}
