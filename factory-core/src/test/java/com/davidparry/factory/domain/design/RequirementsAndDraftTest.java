package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class RequirementsAndDraftTest {

    private static final ComponentDraft DRAFT = new ComponentDraft(List.of(
            new ComponentDraft.Component("refunds", "Refund Service", "refunds payments", List.of("AC-1", "AC-2")),
            new ComponentDraft.Component("audit", "Audit Logger", "records refunds", List.of("AC-2", "AC-3")),
            new ComponentDraft.Component("docs", "Docs", "explains refunds", List.of())), "why");

    @Test
    void theMessageShowsTheRequirementsThenEachComponentWithTheIdsItCites() {
        assertThat(new RequirementsAndDraft("Must refund.\nAC-1: refunds work.\n", DRAFT).render()).isEqualTo("""
                Requirements:
                Must refund.
                AC-1: refunds work.

                Component draft (id | name | requirement ids):
                - refunds | Refund Service | AC-1, AC-2
                - audit | Audit Logger | AC-2, AC-3
                - docs | Docs | none
                """);
    }

    @Test
    void notesFollowTheDraftAndNoNotesLeaveTheMessageAsItWas() {
        String note = "The design review of round 1 found wrong-boundary in the component audit (AC-3): It"
                + " writes refunds. Change: Only record them.";

        assertThat(new RequirementsAndDraft("Must refund.", DRAFT, List.of(note)).render()).isEqualTo("""
                Requirements:
                Must refund.

                Component draft (id | name | requirement ids):
                - refunds | Refund Service | AC-1, AC-2
                - audit | Audit Logger | AC-2, AC-3
                - docs | Docs | none

                Notes:
                - %s
                """.formatted(note));
        assertThat(new RequirementsAndDraft("Must refund.", DRAFT, null))
                .isEqualTo(new RequirementsAndDraft("Must refund.", DRAFT));
        assertThat(new RequirementsAndDraft("Must refund.", DRAFT).notes()).isEmpty();
    }

    @Test
    void theRequirementsAndTheDraftAreRequired() {
        assertThatNullPointerException().isThrownBy(() -> new RequirementsAndDraft(null, DRAFT))
                .withMessage("requirements");
        assertThatNullPointerException().isThrownBy(() -> new RequirementsAndDraft("Must refund.", null))
                .withMessage("draft");
    }
}
