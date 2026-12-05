package com.davidparry.factory.domain.design;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiskListTest {

    @Test
    void aListWithoutRisksIsEmpty() {
        assertThat(new RiskList(null).risks()).isEmpty();
    }
}
