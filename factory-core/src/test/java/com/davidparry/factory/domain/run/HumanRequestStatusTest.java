package com.davidparry.factory.domain.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HumanRequestStatusTest {

    @Test
    void eachStatusHasALowercaseCode() {
        assertThat(HumanRequestStatus.OPEN.code()).isEqualTo("open");
        assertThat(HumanRequestStatus.ANSWERED.code()).isEqualTo("answered");
    }
}
