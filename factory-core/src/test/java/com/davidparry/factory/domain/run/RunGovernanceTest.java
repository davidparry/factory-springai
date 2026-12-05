package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class RunGovernanceTest {

    @Test
    void theOwnerIsTrimmedOrBlankAndTheTierIsRequired() {
        assertThat(new RunGovernance(" Ada Lovelace ", RiskTier.LOW).owner()).isEqualTo("Ada Lovelace");
        assertThat(new RunGovernance(null, RiskTier.LOW).owner()).isEmpty();
        assertThatNullPointerException().isThrownBy(() -> new RunGovernance("Ada Lovelace", null)).withMessage("tier");
    }
}
