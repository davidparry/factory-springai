package com.davidparry.factory.domain.design;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TraceabilityReportTest {

    @Test
    void aReportThatCoversNothingListsNothing() {
        assertThat(new TraceabilityReport(null).coveredRequirementIds()).isEmpty();
    }
}
