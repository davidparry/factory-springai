package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiskTierTest {

    @Test
    void aTierIsReadFromItsCodeOrItsName() {
        assertThat(RiskTier.parse(null)).isEmpty();
        assertThat(RiskTier.parse("  ")).isEmpty();
        assertThat(RiskTier.parse("none")).isEmpty();
        assertThat(RiskTier.parse(" HIGH ")).contains(RiskTier.HIGH);
        assertThat(RiskTier.parse("medium")).contains(RiskTier.MEDIUM);
        assertThat(RiskTier.LOW.code()).isEqualTo("low");
        assertThat(RiskTier.LOW.toString()).isEqualTo("low");
    }
}
