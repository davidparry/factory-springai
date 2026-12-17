package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RuleKindTest {

    @Test
    void onlyAHardConstraintIsKeptFromTheModel() {
        assertThat(RuleKind.values()).filteredOn(kind -> !kind.rendered()).containsExactly(RuleKind.HARD_CONSTRAINT);
        assertThat(RuleKind.values()).extracting(RuleKind::label)
                .containsExactly("Hard constraint", "Required", "Default", "Preference");
    }

    @Test
    void theKindsBindStrongestFirst() {
        assertThat(RuleKind.HARD_CONSTRAINT.atLeast(RuleKind.REQUIRED_PROCEDURE)).isTrue();
        assertThat(RuleKind.REQUIRED_PROCEDURE.atLeast(RuleKind.REQUIRED_PROCEDURE)).isTrue();
        assertThat(RuleKind.DEFAULT.atLeast(RuleKind.REQUIRED_PROCEDURE)).isFalse();
        assertThat(RuleKind.PREFERENCE.atLeast(RuleKind.DEFAULT)).isFalse();
    }
}
