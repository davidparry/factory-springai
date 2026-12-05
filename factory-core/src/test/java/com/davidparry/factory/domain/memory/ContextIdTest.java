package com.davidparry.factory.domain.memory;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ContextIdTest {

    @Test
    void anIdIsTrimmedNeverBlankAndAtMostTwoHundredCharacters() {
        assertThat(new ContextId(" product:billing ")).hasToString("product:billing");
        assertThat(new ContextId("x".repeat(ContextId.MAX_LENGTH)).value()).hasSize(200);
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextId(" ")).withMessageContaining("needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextId(null)).withMessageContaining("needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new ContextId("x".repeat(201)))
                .withMessageContaining("at most 200 characters");
    }
}
