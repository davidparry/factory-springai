package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DesignGuardTest {

    @Test
    void aDraftNeedsAComponentAndEachComponentCitesARequirement() {
        assertThat(DesignGuard.problem(new ComponentDraft(List.of(), ""), "AC-1")).contains("a draft needs a component");
        assertThat(DesignGuard.problem(citing(), "AC-1")).contains("billing cites no requirement");
    }

    @Test
    void withoutRequirementsAnyCitationPasses() {
        assertThat(DesignGuard.problem(citing("AC-9"), null)).isEmpty();
    }

    @Test
    void everyCitedIdMustAppearInTheRequirements() {
        String requirements = "AC-1: invoices are in EUR.";

        assertThat(DesignGuard.problem(citing("AC-1"), requirements)).isEmpty();
        assertThat(DesignGuard.problem(citing("AC-2"), requirements)).contains("AC-2 is not in the requirements");
        assertThat(DesignGuard.problem(citing(" "), requirements)).contains("  is not in the requirements");
    }

    @Test
    void aDraftIsRequired() {
        assertThatNullPointerException().isThrownBy(() -> DesignGuard.problem(null, "AC-1")).withMessage("draft");
    }

    private static ComponentDraft citing(String... ids) {
        return new ComponentDraft(List.of(new ComponentDraft.Component("billing", "Billing", "charges", List.of(ids))),
                "");
    }
}
