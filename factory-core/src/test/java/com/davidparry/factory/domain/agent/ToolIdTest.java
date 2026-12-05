package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ToolIdTest {

    @Test
    void aToolNeedsAnId() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ToolId(null)).withMessage("A tool needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new ToolId(" ")).withMessage("A tool needs an id");
    }
}
