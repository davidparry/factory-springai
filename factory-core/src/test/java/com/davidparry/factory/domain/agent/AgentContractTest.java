package com.davidparry.factory.domain.agent;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class AgentContractTest {

    private static final CheckId GUARD = new CheckId("readiness-guard");

    @Test
    void aPackThatSaysNothingIsOnVersionOneRequiringNoCheck() {
        assertThat(AgentContract.defaults()).isEqualTo(new AgentContract(1, null));
        assertThat(AgentContract.defaults().requiredChecks()).isEmpty();
    }

    @Test
    void aContractStartsAtVersionOneAndListsEachCheckOnce() {
        assertThat(new AgentContract(2, List.of(GUARD)).requiredChecks()).containsExactly(GUARD);
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentContract(0, List.of()))
                .withMessage("A contract version starts at 1, not 0");
        assertThatIllegalArgumentException().isThrownBy(() -> new AgentContract(1, List.of(GUARD, GUARD)))
                .withMessage("A contract lists a required check more than once");
    }
}
