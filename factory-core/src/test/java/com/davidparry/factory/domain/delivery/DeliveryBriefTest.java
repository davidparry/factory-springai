package com.davidparry.factory.domain.delivery;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;

import static com.davidparry.factory.domain.delivery.DeliveryFixtures.AFTER;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.BEFORE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.CANDIDATE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.DESIGN;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.ORDER;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.ORDER_TEST;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.SCENARIO;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.STORY;
import static org.assertj.core.api.Assertions.assertThat;

class DeliveryBriefTest {

    @Test
    void rendersTheReviewedInputsAndFeedbackBeforeAnEditHasBeenApplied() {
        DeliveryBrief brief = DeliveryFixtures.brief();

        assertThat(brief.render()).startsWith(STORY).contains(
                "Technical design:\n" + DESIGN,
                "Confirmed requirements:", "Then the paid order retains its tax",
                "Project facts:\nCheckout shop", "Unit core: maven, java",
                "Reviewed scenarios:", SCENARIO,
                "Reviewed tests and observed RED outcomes:", ORDER_TEST,
                "Feedback:\nPreserve rounding.\nKeep the public API unchanged.")
                .doesNotContain("Observed change", "Independent build evidence");
    }

    @Test
    void addsBeforeAndAfterContentAsSoonAsItIsObservedAndBuildEvidenceWhenAvailable() {
        DeliveryEvidence evidence = DeliveryFixtures.evidence();
        DeliveryBrief applied = withEvidence(evidence, null);
        DeliveryBuild build = new DeliveryBuild(CANDIDATE, DeliveryBuild.Status.REVISE, List.of(),
                List.of("Coverage check failed"));

        assertThat(applied.render()).contains("Observed change (before and after content):", CANDIDATE, BEFORE, AFTER)
                .doesNotContain("Independent build evidence");
        assertThat(withEvidence(evidence, build).render()).startsWith(applied.render())
                .contains("Independent build evidence:", "REVISE", "Coverage check failed");
    }

    @Test
    void refreshingTheBriefReplacesCurrentContextButKeepsTheReviewedBasisAndCandidateEvidence() {
        DeliveryEvidence evidence = DeliveryFixtures.evidence();
        DeliveryBuild build = new DeliveryBuild(CANDIDATE, DeliveryBuild.Status.REVISE, List.of(),
                List.of("Coverage check failed"));
        DeliveryBrief previous = withEvidence(evidence, build);
        List<SpecRequirement> current = List.of(new SpecRequirement("shop", ORDER, "Retain order tax",
                List.of("Then the paid order retains tax rounded to cents")));
        ProjectFacts facts = ProjectFacts.none();
        List<String> feedback = List.of("Keep rounding in the checkout service.");

        DeliveryBrief refreshed = previous.with(current, facts, feedback);

        assertThat(refreshed).isEqualTo(new DeliveryBrief(previous.story(), previous.design(), previous.scenarios(),
                previous.tests(), current, facts, feedback, previous.redFingerprint(), evidence, build));
        assertThat(refreshed.render()).contains("retains tax rounded to cents", "no checkout was inspected",
                "Feedback:\nKeep rounding in the checkout service.")
                .doesNotContain("Copy receipt tax", "Checkout shop", "Preserve rounding.");
    }

    private static DeliveryBrief withEvidence(DeliveryEvidence evidence, DeliveryBuild build) {
        DeliveryBrief brief = DeliveryFixtures.brief();
        return new DeliveryBrief(brief.story(), brief.design(), brief.scenarios(), brief.tests(), brief.requirements(),
                brief.project(), brief.notes(), brief.redFingerprint(), evidence, build);
    }
}
