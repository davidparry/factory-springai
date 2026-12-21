package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DesignBriefsTest {

    private static final String REQUIREMENTS = "Must refund.\nAC-1: refunds work.\n";

    private static final ComponentDraft DRAFT = new ComponentDraft(List.of(
            new ComponentDraft.Component("refunds", "Refund Service", "refunds payments", List.of("AC-1", "AC-2")),
            new ComponentDraft.Component("audit", "Audit Logger", "", List.of())), " Refunds and their audit. ");

    private static final TaskPlan PLAN = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", " refund a payment "),
            new TaskPlan.Task("t2", "AC-2", "log the refund")));

    private static final String NOTE = "The design review of round 1 found extra-task in the task t2 (AC-2): Nothing"
            + " asks for a log. Change: Drop t2.";

    @Test
    void theFirstRoundOfTheComponentsIsShownTheRequirementsTextAsItIs() {
        String text = "Survey picture.\n\n" + REQUIREMENTS;

        assertThat(new ComponentBrief(text).render()).isSameAs(text);
        assertThat(new ComponentBrief(text, null, null).render()).isEqualTo(text);
        assertThat(JsonFixtures.MAPPER.readValue("{\"text\":\"Must refund.\"}", ComponentBrief.class))
                .isEqualTo(new ComponentBrief("Must refund.", null, List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentBrief(" "))
                .withMessage("A component brief needs the requirements text");
        assertThatIllegalArgumentException().isThrownBy(() -> new ComponentBrief(null))
                .withMessage("A component brief needs the requirements text");
    }

    @Test
    void aLaterRoundOfTheComponentsIsShownItsEarlierDraftAndWhatTheReviewFound() {
        assertThat(new ComponentBrief(REQUIREMENTS, DRAFT, List.of(NOTE)).render()).isEqualTo("""
                Must refund.
                AC-1: refunds work.

                Your earlier draft (id | name | responsibility | requirement ids):
                - refunds | Refund Service | refunds payments | AC-1, AC-2
                - audit | Audit Logger | none | none
                Rationale: Refunds and their audit.

                Notes:
                - %s
                """.formatted(NOTE));
        assertThat(new ComponentBrief(REQUIREMENTS, null, List.of(NOTE)).render()).isEqualTo("""
                Must refund.
                AC-1: refunds work.

                Notes:
                - %s
                """.formatted(NOTE));
    }

    @Test
    void theFirstRoundOfTheTaskPlanIsShownWhatItWasShownBefore() {
        String before = new RequirementsAndDraft(REQUIREMENTS, DRAFT).render();

        assertThat(new TaskPlanBrief(REQUIREMENTS, DRAFT).render()).isEqualTo(before).isEqualTo("""
                Requirements:
                Must refund.
                AC-1: refunds work.

                Component draft (id | name | requirement ids):
                - refunds | Refund Service | AC-1, AC-2
                - audit | Audit Logger | none
                """);
        assertThat(new TaskPlanBrief(REQUIREMENTS, DRAFT, null, null).render()).isEqualTo(before);
        assertThat(JsonFixtures.MAPPER.readValue("{\"requirements\":\"Must refund.\",\"draft\":{\"components\":[{\"id\":"
                + "\"refunds\",\"name\":\"Refund Service\",\"requirementIds\":[\"AC-1\"]}]}}", TaskPlanBrief.class).render())
                .isEqualTo(new RequirementsAndDraft("Must refund.", new ComponentDraft(List.of(new ComponentDraft.Component(
                        "refunds", "Refund Service", null, List.of("AC-1"))), null)).render());
        assertThatNullPointerException().isThrownBy(() -> new TaskPlanBrief(null, DRAFT)).withMessage("requirements");
        assertThatNullPointerException().isThrownBy(() -> new TaskPlanBrief(REQUIREMENTS, null)).withMessage("draft");
    }

    @Test
    void aLaterRoundOfTheTaskPlanIsShownItsEarlierPlanAndWhatTheReviewFound() {
        assertThat(new TaskPlanBrief(REQUIREMENTS, DRAFT, PLAN, List.of(NOTE)).render()).isEqualTo("""
                Requirements:
                Must refund.
                AC-1: refunds work.

                Component draft (id | name | requirement ids):
                - refunds | Refund Service | AC-1, AC-2
                - audit | Audit Logger | none

                Your earlier plan (id | requirement id | summary):
                - t1 | AC-1 | refund a payment
                - t2 | AC-2 | log the refund

                Notes:
                - %s
                """.formatted(NOTE));
    }

    @Test
    void theDesignReviewIsShownTheRequirementsTheDraftWithItsResponsibilitiesTheRisksAndThePlan() {
        DesignReviewBrief brief = new DesignReviewBrief(" " + REQUIREMENTS, DRAFT,
                new RiskList(List.of(" AC-2 may need a person ")), PLAN, List.of(NOTE));

        assertThat(brief.render()).isEqualTo("""
                Requirements:
                Must refund.
                AC-1: refunds work.

                Component draft (id | name | responsibility | requirement ids):
                - refunds | Refund Service | refunds payments | AC-1, AC-2
                - audit | Audit Logger | none | none
                Rationale: Refunds and their audit.

                Risks:
                - AC-2 may need a person

                Task plan (id | requirement id | summary):
                - t1 | AC-1 | refund a payment
                - t2 | AC-2 | log the refund

                Notes:
                - %s
                """.formatted(NOTE));
    }

    @Test
    void aDesignReviewBriefLeavesOutTheRisksAndNotesItLacks() {
        ComponentDraft bare = new ComponentDraft(List.of(new ComponentDraft.Component("refunds", "Refunds",
                "refunds payments", List.of("AC-1"))), null);

        assertThat(new DesignReviewBrief(REQUIREMENTS, bare, null, null, null).render()).isEqualTo("""
                Requirements:
                Must refund.
                AC-1: refunds work.

                Component draft (id | name | responsibility | requirement ids):
                - refunds | Refunds | refunds payments | AC-1

                Task plan (id | requirement id | summary):
                """);
        assertThatNullPointerException().isThrownBy(() -> new DesignReviewBrief(null, bare, null, null, null))
                .withMessage("requirements");
        assertThatNullPointerException().isThrownBy(() -> new DesignReviewBrief(REQUIREMENTS, null, null, null, null))
                .withMessage("draft");
    }
}
