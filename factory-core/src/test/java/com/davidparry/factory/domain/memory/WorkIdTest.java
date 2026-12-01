package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class WorkIdTest {

    @Test
    void aWorkIdIsTrimmedAndNeverBlank() {
        assertThat(new WorkId(" REQ-1 ")).hasToString("REQ-1");
        assertThatIllegalArgumentException().isThrownBy(() -> new WorkId(" ")).withMessageContaining("work id");
        assertThatIllegalArgumentException().isThrownBy(() -> new WorkId(null));
    }
}
