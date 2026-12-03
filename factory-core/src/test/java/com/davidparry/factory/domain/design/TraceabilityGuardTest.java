package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TraceabilityGuardTest {

    private static final ComponentDraft BILLING = ComponentDraft.named("billing", "Billing");

    private final TraceabilityReport covering = new TraceabilityReport(List.of("AC-1"));

    @Test
    void aMissingComponentDraftFails() {
        assertThat(TraceabilityGuard.problem(this.covering, null, null)).contains("the component draft is missing");
    }

    @Test
    void aReportThatDropsADraftRequirementIdFails() {
        assertThat(TraceabilityGuard.problem(new TraceabilityReport(List.of()), BILLING, null))
                .contains("AC-1 is absent from the report");
    }

    @Test
    void aReportIdThatIsNotOnTheDraftFails() {
        assertThat(TraceabilityGuard.problem(new TraceabilityReport(List.of("AC-1", "AC-9")), BILLING, null))
                .contains("AC-9 is absent from the draft");
    }

    @Test
    void aTaskWhoseRequirementIdIsNotOnTheDraftFails() {
        TaskPlan invented = new TaskPlan(List.of(new TaskPlan.Task("t1", "MADE-UP", "invented")));

        assertThat(TraceabilityGuard.problem(this.covering, BILLING, invented))
                .contains("MADE-UP is absent from the draft");
    }

    @Test
    void aMatchingReportPasses() {
        TaskPlan plan = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "charge in EUR")));

        assertThat(TraceabilityGuard.problem(this.covering, BILLING, plan)).isEmpty();
        assertThat(TraceabilityGuard.problem(this.covering, BILLING, null)).isEmpty();
    }
}
