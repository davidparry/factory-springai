package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SkillIdTest {

    @Test
    void aSkillNeedsAnId() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SkillId(null)).withMessage("A skill needs an id");
        assertThatIllegalArgumentException().isThrownBy(() -> new SkillId(" ")).withMessage("A skill needs an id");
    }
}
