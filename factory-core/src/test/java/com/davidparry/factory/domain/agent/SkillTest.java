package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SkillTest {

    private static final SkillId ID = new SkillId("cite");

    @Test
    void aSkillNeedsATitleAndABody() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Skill(ID, null, "body"))
                .withMessage("Skill cite needs a title");
        assertThatIllegalArgumentException().isThrownBy(() -> new Skill(ID, " ", "body"))
                .withMessage("Skill cite needs a title");
        assertThatIllegalArgumentException().isThrownBy(() -> new Skill(ID, "Cite", null))
                .withMessage("Skill cite needs a body");
        assertThatIllegalArgumentException().isThrownBy(() -> new Skill(ID, "Cite", " "))
                .withMessage("Skill cite needs a body");
    }
}
