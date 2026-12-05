package com.davidparry.factory.domain.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PageValuesTest {

    @Test
    void aReviewWithoutAReasonOrAFailedStepWithoutOutputReadsAsEmpty() {
        PageValues values = new PageValues("w", "readiness", "readiness#1", null, 0, null);

        assertThat(values.reason()).isEmpty();
        assertThat(values.output()).isEmpty();
    }
}
