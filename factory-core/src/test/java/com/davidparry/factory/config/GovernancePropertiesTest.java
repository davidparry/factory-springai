package com.davidparry.factory.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GovernancePropertiesTest {

    @Test
    void theOwnerIsTrimmedAndTheSwitchStartsOffUnlessSet() {
        assertThat(new GovernanceProperties(null, null).owner()).isEmpty();
        assertThat(new GovernanceProperties(null, null).killSwitchEngaged()).isFalse();
        assertThat(new GovernanceProperties("  Ada  ", false).owner()).isEqualTo("Ada");
        assertThat(new GovernanceProperties("Ada", false).killSwitchEngaged()).isFalse();
        assertThat(new GovernanceProperties("Ada", true).killSwitchEngaged()).isTrue();
    }
}
