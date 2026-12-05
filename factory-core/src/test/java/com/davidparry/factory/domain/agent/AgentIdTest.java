package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AgentIdTest {

    @Test
    void anAgentNeedsAnId() {
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentId(null)).withMessage("An agent needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentId(" ")).withMessage("An agent needs an id");
    }
}
