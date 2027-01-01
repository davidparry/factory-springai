package com.davidparry.factory.domain.route;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestRun;

import static org.assertj.core.api.Assertions.assertThat;

class RouteRulesTest {

    private static final DesignReview.Finding COMPONENT = new DesignReview.Finding("component", "billing", "AC-1",
            "mixed-responsibilities", "Billing also mails receipts.", "Give receipts a component.");

    private static final DesignReview.Finding TASK = new DesignReview.Finding("task", "t2", "AC-2", "extra-task",
            "Nothing asks for an export.", "Drop t2.");

    private static final ArchitectureReview.Finding SCENARIO = new ArchitectureReview.Finding("scenario",
            "src/test/resources/features/charge.feature#A charge is recorded", "REQ-1", "misstated-rule",
            "The requirement records only accepted charges.", "Say the charge is accepted first.", "");

    private static final ArchitectureReview.Finding CODE = new ArchitectureReview.Finding("stub", "com.shop.Charger",
            "REQ-1", "belongs-on-existing-type", "The ledger records charges.", "Add record to the ledger.",
            "com.shop.Ledger");

    private static final TestRun RED = new TestRun("shop", ".", TestRun.RED, TestRun.FAILED, true, 1, 1, 1, 0, 0,
            List.of(new TestRun.Outcome("com.shop.LedgerTest > recordsCharge", "failed", "AssertionError",
                    "The charge was missing", "")), "");

    @Test
    void reviewsAndBlockersNameTheStepTheySendTheRunBackTo() {
        assertThat(RouteRules.designSentTo(new DesignReview(DesignReview.REVISE, List.of(COMPONENT, TASK), false)))
                .isEqualTo(AgentId.DESIGN_COMPONENTS);
        assertThat(RouteRules.designSentTo(new DesignReview(DesignReview.REVISE, List.of(TASK), false)))
                .isEqualTo(AgentId.DESIGN_TASK_PLAN);
        assertThat(RouteRules.testSentTo(new ArchitectureReview(ArchitectureReview.REVISE, List.of(SCENARIO, CODE),
                false))).isEqualTo(AgentId.TESTS_SCENARIOS);
        assertThat(RouteRules.testSentTo(new ArchitectureReview(ArchitectureReview.REVISE, List.of(CODE), false)))
                .isEqualTo(AgentId.TESTS_UNIT);
        assertThat(RouteRules.blockerSentTo(new DevelopmentDraft.Blocker(DevelopmentDraft.Target.SCENARIO, "shop",
                "src/test/resources/features/charge.feature", "Say the charge is accepted.")))
                .isEqualTo(AgentId.TESTS_SCENARIOS);
        assertThat(RouteRules.blockerSentTo(new DevelopmentDraft.Blocker(DevelopmentDraft.Target.TEST, "shop",
                "src/test/java/com/shop/LedgerTest.java", "Assert the stored total.")))
                .isEqualTo(AgentId.TESTS_UNIT);
    }

    @Test
    void aReviewProceedsUnlessACriticalFindingBlocksItAndASpentRoundStops() {
        assertThat(RouteRules.outcome(true, false, false, false)).isEqualTo(RouteRules.Outcome.PROCEED);
        assertThat(RouteRules.outcome(false, true, false, false)).isEqualTo(RouteRules.Outcome.PROCEED);
        assertThat(RouteRules.outcome(true, true, true, false)).isEqualTo(RouteRules.Outcome.AGAIN);
        assertThat(RouteRules.outcome(false, false, false, true)).isEqualTo(RouteRules.Outcome.SPENT);
        assertThat(RouteRules.outcome(true, false, true, true)).isEqualTo(RouteRules.Outcome.SPENT);
        assertThat(RouteRules.Outcome.values()).containsExactly(RouteRules.Outcome.PROCEED, RouteRules.Outcome.AGAIN,
                RouteRules.Outcome.SPENT);
    }

    @Test
    void deliveryNeedsAFingerprintAndEveryRedRunToHaveFailedAsRecorded() {
        assertThat(RouteRules.deliverable(brief(" ", List.of(RED)))).isFalse();
        assertThat(RouteRules.deliverable(brief("reviewed-red", List.of()))).isFalse();
        assertThat(RouteRules.deliverable(brief("reviewed-red", List.of(RED)))).isTrue();
        assertThat(RouteRules.deliverable(brief("reviewed-red", List.of(new TestRun("shop", ".", TestRun.RED,
                TestRun.PASSED, true, 0, 1, 0, 0, 0, List.of(), ""))))).isFalse();
        assertThat(RouteRules.deliverable(brief("reviewed-red", List.of(new TestRun("shop", ".", TestRun.RED,
                TestRun.FAILED, false, 1, 1, 1, 0, 0, RED.outcomes(), "did not compile"))))).isFalse();
        assertThat(RouteRules.deliverable(brief("reviewed-red", List.of(new TestRun("shop", ".", TestRun.RED,
                TestRun.FAILED, true, 1, 1, 2, 0, 0, RED.outcomes(), "count mismatch"))))).isFalse();
    }

    @Test
    void aHighRiskRunAsksAPersonToConfirmAndSecurityRequirementsAreListedOnce() {
        assertThat(RouteRules.confirms(new RunGovernance("Ada", RiskTier.HIGH))).isTrue();
        assertThat(RouteRules.confirms(new RunGovernance("Ada", RiskTier.LOW))).isFalse();
        SecurityReport first = SecurityReport.of(SecurityReport.BASELINE, new SecurityReview("noted", 0.9, List.of(),
                List.of("Encrypt the charge.", "Log without the card."), List.of()));
        SecurityReport second = SecurityReport.of(SecurityReport.DESIGN, new SecurityReview("noted", 0.9, List.of(
                new SecurityFinding("data", "low", "logged", "file", "drop it", "")),
                List.of("Encrypt the charge.", "Keep the audit trail."), List.of()));
        assertThat(RouteRules.required(List.of(first, second)))
                .containsExactly("Encrypt the charge.", "Log without the card.", "Keep the audit trail.");
        assertThat(RouteRules.secured("Must do X.", List.of())).isEqualTo("Must do X.");
        assertThat(RouteRules.secured("Must do X.", List.of("Encrypt the charge.")))
                .contains("Must do X.", "Security requirement 1: Encrypt the charge.");
        SecurityReport proposed = SecurityReport.of(SecurityReport.BASELINE, new SecurityReview("noted", 0.9, List.of(),
                List.of("Log without the card."), List.of(), List.of(
                        new com.davidparry.factory.domain.assurance.SecurityProposal("open", "critical", "close it",
                                "Close the opening."),
                        new com.davidparry.factory.domain.assurance.SecurityProposal("logged", "low", "drop it",
                                "Drop the card."))));
        assertThat(RouteRules.required(List.of(proposed)))
                .containsExactly("Close the opening.", "Drop the card.", "Log without the card.");
        assertThat(RouteRules.required(List.of(proposed), false)).containsExactly("Close the opening.");
        SecurityReport blank = SecurityReport.of(SecurityReport.BASELINE, new SecurityReview("noted", 0.9, List.of(),
                List.of(), List.of(), List.of(
                        new com.davidparry.factory.domain.assurance.SecurityProposal("open", "critical", "close it",
                                " "),
                        new com.davidparry.factory.domain.assurance.SecurityProposal("logged", "low", "drop it", ""))));
        assertThat(RouteRules.required(List.of(blank))).isEmpty();
        assertThat(RouteRules.required(List.of(blank), false)).isEmpty();
    }

    private static DeliveryBrief brief(String redTree, List<TestRun> runs) {
        RedTests tests = new RedTests(List.of(), List.of(), null).withRuns(runs.isEmpty() ? null : runs.getFirst(),
                runs, redTree);
        return new DeliveryBrief("Record accepted charges", new TechnicalDesign(List.of(), "Use the ledger."),
                new ScenarioDraft(List.of()), tests, List.of(), ProjectFacts.none(), List.of(), redTree, null, null);
    }
}
