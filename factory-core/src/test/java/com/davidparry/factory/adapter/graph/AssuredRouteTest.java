package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.assurance.AssuranceBoard;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Assured;
import com.davidparry.factory.domain.assurance.OptionScore;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityRating;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/** The checkpoints an assured run adds, read from the board. */
class AssuredRouteTest {

    private static final String STORY = "Must do X. AC-1: X happens.";

    private static final ComponentDraft DRAFTED = ComponentDraft.named("one", "Billing");

    private final RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
            new WorkId("REQ-7"));

    @Test
    void aRunWithoutTheMarkKeepsItsRoute() {
        assertThat(AssuredRoute.on(this.board)).isFalse();
        assertThat(AssuredRoute.accept(this.board, "verified", STORY))
                .isEqualTo(FactoryRoute.Route.to(FactoryRoute.COMPLETE, "verified"));
    }

    @Test
    void anAssuredRunRunsTheCheckpointBeforeItCompletes() {
        assure();

        FactoryRoute.Route route = AssuredRoute.accept(this.board, "verified", STORY);

        assertThat(route.node()).isEqualTo(AgentId.SECURITY_REVIEW.value());
        assertThat(route.step().key()).isEqualTo(AssuredRoute.key(SecurityReport.ACCEPTANCE, 1));
        assertThat(route.step().agent()).isEqualTo(AgentId.SECURITY_REVIEW);
    }

    @Test
    void aClearCheckpointLetsTheRunComplete() {
        assure();
        reviewed(SecurityReport.ACCEPTANCE, clear());

        assertThat(AssuredRoute.accept(this.board, "verified", STORY))
                .isEqualTo(FactoryRoute.Route.to(FactoryRoute.COMPLETE, "verified"));
    }

    @Test
    void aCriticalFindingStopsTheRunAndNoApprovalPassesIt() {
        assure();
        reviewed(SecurityReport.BASELINE, critical());

        assertThat(AssuredRoute.gate(this.board, SecurityReport.BASELINE, 1, STORY))
                .contains(FactoryRoute.Route.to(FactoryRoute.ESCALATE, AssuredRoute.BLOCKED));
    }

    @Test
    void aCriticalProposalIsAcceptedAsTheFirstRequirementWhenAutoApproveIsOn() {
        assure();
        reviewed(SecurityReport.BASELINE, proposed());

        assertThat(AssuredRoute.gate(this.board, SecurityReport.BASELINE, 1, STORY)).isEmpty();
        assertThat(AssuredRoute.required(this.board)).containsExactly("Drop the card from the log.",
                "Encrypt the charge.");
    }

    @Test
    void aLaterCheckpointStillBlocksWhenTheSameCriticalFindingIsOpen() {
        assure();
        reviewed(SecurityReport.BASELINE, proposed());
        reviewed(SecurityReport.DESIGN, proposed());

        assertThat(AssuredRoute.gate(this.board, SecurityReport.DESIGN, 1, STORY))
                .contains(FactoryRoute.Route.to(FactoryRoute.ESCALATE, AssuredRoute.BLOCKED));
    }

    @Test
    void aCriticalProposalWaitsForAPersonWhenAutoApproveIsOff() {
        assure();
        AssuranceBoard.record(this.board, JsonFixtures.codec(),
                new com.davidparry.factory.domain.assurance.SecurityReviewPolicy(false));
        reviewed(SecurityReport.BASELINE, proposed());

        assertThat(AssuredRoute.gate(this.board, SecurityReport.BASELINE, 1, STORY))
                .contains(FactoryRoute.Route.to(FactoryRoute.AWAIT_PERSON, AssuredRoute.PROPOSAL));
        assertThat(AssuredRoute.required(this.board)).containsExactly("Drop the card from the log.");
        assertThat(AssuredRoute.pendingProposal(this.board)).isPresent();

        long attempt = this.board.succeeded(AssuredRoute.key(SecurityReport.BASELINE, 1)).orElseThrow().entry()
                .sequence();
        this.board.record(new com.davidparry.factory.domain.run.HumanRequest("prop", "security.review",
                AssuredRoute.key(SecurityReport.BASELINE, 1).value(), "review", "always", 1, "", 0, attempt,
                "Accept the proposal", "<p>ok</p>", "{}", "{}", List.of("approve"), List.of(), 10L, 20L), List.of());
        this.board.appendAtHead(com.davidparry.factory.domain.memory.Producer.human(),
                List.of(JsonFixtures.codec().entry(com.davidparry.factory.domain.memory.MemoryId.HUMAN_DECISIONS,
                        new com.davidparry.factory.domain.run.HumanDecision("prop",
                                AssuredRoute.key(SecurityReport.BASELINE, 1).value(),
                                com.davidparry.factory.domain.agent.HumanOutcome.APPROVE.code(), "", "{}", 15L, "prop",
                                "", ""))));
        assertThat(AssuredRoute.gate(this.board, SecurityReport.BASELINE, 1, STORY)).isEmpty();
        assertThat(AssuredRoute.required(this.board)).contains("Encrypt the charge.");
        assertThat(AssuredRoute.pendingProposal(this.board)).isEmpty();
    }

    @Test
    void aClearOrUnproposedCheckpointLeavesNoProposalWaiting() {
        assure();
        AssuranceBoard.record(this.board, JsonFixtures.codec(),
                new com.davidparry.factory.domain.assurance.SecurityReviewPolicy(false));
        reviewed(SecurityReport.BASELINE, clear());

        assertThat(AssuredRoute.pendingProposal(this.board)).isEmpty();
        assertThat(AssuredRoute.required(this.board)).isEmpty();

        reviewed(SecurityReport.DESIGN, critical());
        assertThat(AssuredRoute.pendingProposal(this.board)).isEmpty();
        this.board.recordFailure(AttemptContext.first(AssuredRoute.key(SecurityReport.CODE, 1)),
                AgentId.SECURITY_REVIEW, new StepFailure.Fatal(ReasonCode.UNEXPECTED, "down"));
        assertThat(AssuredRoute.required(this.board)).isEmpty();
    }

    @Test
    void theNewestWaitingProposalIsTheOneAPersonIsAskedAbout() {
        assure();
        AssuranceBoard.record(this.board, JsonFixtures.codec(),
                new com.davidparry.factory.domain.assurance.SecurityReviewPolicy(false));
        reviewed(SecurityReport.BASELINE, proposed());
        reviewed(SecurityReport.DESIGN, proposed());

        assertThat(AssuredRoute.pendingProposal(this.board).orElseThrow().attempt().step())
                .isEqualTo(AssuredRoute.key(SecurityReport.DESIGN, 1).value());
    }

    @Test
    void aBlockedRatingWithNoWholeChangeTitleIsNotTreatedAsARepeat() {
        assure();
        SecurityReview review = new SecurityReview("exposed", 0.9, List.of(new SecurityFinding("data", "critical",
                "Charge data is logged", "the log line prints the card", "drop the card from the log", "primary")),
                List.of("Encrypt the charge."), List.of(),
                List.of(new com.davidparry.factory.domain.assurance.SecurityProposal("Charge data is logged",
                        "critical", "drop the card from the log", "Drop the card from the log.")));
        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(SecurityReport.BASELINE, 1)),
                AgentId.SECURITY_REVIEW,
                new SecurityReport(SecurityReport.BASELINE, new SecurityRating(10, "F", 0.9, true), review));

        assertThat(AssuredRoute.gate(this.board, SecurityReport.BASELINE, 1, STORY)).isEmpty();
        assertThat(AssuredRoute.required(this.board)).contains("Drop the card from the log.");
    }

    @Test
    void theSelectionComparesTheOptionsThenChooses() {
        assure();

        FactoryRoute.Route compare = AssuredRoute.selection(this.board, STORY, DRAFTED).orElseThrow();
        assertThat(compare.step().key()).isEqualTo(AssuredRoute.key(SecurityReport.ALTERNATIVES, 1));

        reviewed(SecurityReport.ALTERNATIVES, clear());
        FactoryRoute.Route choose = AssuredRoute.selection(this.board, STORY, DRAFTED).orElseThrow();
        assertThat(choose.step().agent()).isEqualTo(AgentId.ARCHITECTURE_SELECT);
    }

    @Test
    void aSelectionThatKeepsNothingEscalates() {
        assure();
        reviewed(SecurityReport.ALTERNATIVES, clear());
        selected(Selection.of(List.of("primary"), scores(0), clear(), false));

        assertThat(AssuredRoute.selection(this.board, STORY, DRAFTED))
                .contains(FactoryRoute.Route.to(FactoryRoute.ESCALATE, AssuredRoute.NO_OPTION));
    }

    @Test
    void aHighRiskSelectionWaitsForAPerson() {
        assure();
        reviewed(SecurityReport.ALTERNATIVES, scored(80));
        selected(Selection.of(List.of("primary"), scores(80), scored(80), true));

        assertThat(AssuredRoute.selection(this.board, STORY, DRAFTED))
                .contains(FactoryRoute.Route.to(FactoryRoute.ESCALATE, AssuredRoute.CONFIRM));

        long attempt = this.board.succeeded(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1)).orElseThrow().entry()
                .sequence();
        this.board.record(new com.davidparry.factory.domain.run.HumanRequest("sel", "architecture.select",
                "architecture.select#1", "review", "output", 1, "", 0, attempt, "Confirm the option", "<p>ok</p>",
                "{}", "{}", List.of("approve"), List.of(), 10L, 20L), List.of());
        this.board.appendAtHead(com.davidparry.factory.domain.memory.Producer.human(),
                List.of(JsonFixtures.codec().entry(com.davidparry.factory.domain.memory.MemoryId.HUMAN_DECISIONS,
                        new com.davidparry.factory.domain.run.HumanDecision("sel", "architecture.select#1",
                                com.davidparry.factory.domain.agent.HumanOutcome.APPROVE.code(), "", "{}", 15L, "sel",
                                "", ""))));
        assertThat(AssuredRoute.selection(this.board, STORY, DRAFTED)).isEmpty();
    }

    @Test
    void aChosenOptionBecomesTheDraftLaterStepsBuildOn() {
        assure();
        reviewed(SecurityReport.ALTERNATIVES, scored(80));
        selected(Selection.of(List.of("primary"), scores(80), scored(80), false));

        assertThat(AssuredRoute.chosen(this.board, DRAFTED).components()).isEqualTo(DRAFTED.components());
        assertThat(AssuredRoute.selection(this.board, STORY, DRAFTED)).isEmpty();
    }

    @Test
    void aCriticalFindingBecomesAComponentFindingOnTheDesign() {
        DesignReview review = new DesignReview(DesignReview.APPROVED, List.of(), false);

        DesignReview joined = AssuredRoute.joined(review, SecurityReport.of(SecurityReport.DESIGN, critical()),
                DRAFTED);

        assertThat(joined.verdict()).isEqualTo(DesignReview.REVISE);
        assertThat(joined.findings()).singleElement().extracting(DesignReview.Finding::kind)
                .isEqualTo("unmet-security");
    }

    @Test
    void aClearReviewLeavesTheDesignAsItWas() {
        DesignReview review = new DesignReview(DesignReview.APPROVED, List.of(), false);

        assertThat(AssuredRoute.joined(review, SecurityReport.of(SecurityReport.DESIGN, clear()), DRAFTED))
                .isSameAs(review);
    }

    @Test
    void securityRequirementsCarryForwardFromCheckpointsThatStand() {
        assure();
        reviewed(SecurityReport.BASELINE, withRequirement("Encrypt the charge."));

        assertThat(AssuredRoute.required(this.board)).containsExactly("Encrypt the charge.");
    }

    @Test
    void aReviewTheAgentRecordedStillGatesTheCheckpoint() {
        assure();
        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(SecurityReport.BASELINE, 1)),
                AgentId.SECURITY_REVIEW, withRequirement("Encrypt the charge."));

        assertThat(AssuredRoute.gate(this.board, SecurityReport.BASELINE, 1, STORY)).isEmpty();
        assertThat(AssuredRoute.required(this.board)).containsExactly("Encrypt the charge.");
        assertThat(AssuredRoute.report(this.board, SecurityReport.BASELINE, 1).orElseThrow().checkpoint())
                .isEqualTo(SecurityReport.BASELINE);
    }

    private void assure() {
        AssuranceBoard.record(this.board, JsonFixtures.codec(), Assured.CURRENT);
    }

    private void reviewed(String checkpoint, SecurityReview review) {
        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(checkpoint, 1)), AgentId.SECURITY_REVIEW,
                SecurityReport.of(checkpoint, review));
    }

    private void selected(Selection selection) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1)),
                AgentId.ARCHITECTURE_SELECT, selection);
    }

    private static SecurityReview clear() {
        return new SecurityReview("clear", 0.9, List.of(), List.of(), List.of());
    }

    private static SecurityReview critical() {
        return new SecurityReview("exposed", 0.9, List.of(new SecurityFinding("data", "critical", "Charge data is "
                + "logged", "the log line prints the card", "drop the card from the log", "")), List.of(), List.of());
    }

    private static SecurityReview withRequirement(String requirement) {
        return new SecurityReview("noted", 0.9, List.of(), List.of(requirement), List.of());
    }

    private static SecurityReview proposed() {
        return new SecurityReview("exposed", 0.9, List.of(new SecurityFinding("data", "critical", "Charge data is "
                + "logged", "the log line prints the card", "drop the card from the log", "")),
                List.of("Encrypt the charge."), List.of(),
                List.of(new com.davidparry.factory.domain.assurance.SecurityProposal("Charge data is logged",
                        "critical", "drop the card from the log", "Drop the card from the log.")));
    }

    private static SecurityReview scored(int score) {
        return new SecurityReview("scored", 0.9, List.of(), List.of(), List.of(new OptionScore("primary", score,
                "fits")));
    }

    private static OptionScores scores(int score) {
        return new OptionScores(List.of(new OptionScore("primary", score, "fits")));
    }
}
