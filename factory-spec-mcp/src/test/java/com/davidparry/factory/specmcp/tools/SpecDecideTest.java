package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.specmcp.catalog.Acceptance;
import com.davidparry.factory.specmcp.catalog.Decomposition;
import com.davidparry.factory.specmcp.catalog.Proposal;
import com.davidparry.factory.specmcp.catalog.Requirement;

import static com.davidparry.factory.specmcp.tools.Project.actionable;
import static com.davidparry.factory.specmcp.tools.Project.ask;
import static com.davidparry.factory.specmcp.tools.Project.bare;
import static com.davidparry.factory.specmcp.tools.Project.child;
import static com.davidparry.factory.specmcp.tools.Project.proposal;
import static com.davidparry.factory.specmcp.tools.Project.question;
import static org.assertj.core.api.Assertions.assertThat;

class SpecDecideTest {

    @TempDir
    Path dir;

    Project project;

    @BeforeEach
    void project() {
        this.project = new Project(this.dir);
    }

    /**
     * ASK-001 with a row in each state: 1 accepted by REQ-001, 2 pending for the unaccepted REQ-002, 3 a bare
     * title, 4 a full wording no requirement stands for yet, 5 accepted by a requirement that is gone. Question
     * 1 is open and 2 is open and blocking.
     */
    private void decomposed() {
        Requirement accepted = child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC);
        Requirement unaccepted = child("REQ-002", "Refund the card", "ASK-001", null);
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001", "REQ-002");
        ask.proposals = new ArrayList<>(List.of(proposal(1, accepted, Proposal.Status.ACCEPTED, "REQ-001"),
                proposal(2, unaccepted, Proposal.Status.PENDING, "REQ-002"), bare(3, "Store the card"),
                proposal(4, actionable("REQ-904", "Show the receipt"), Proposal.Status.PENDING, null),
                proposal(5, actionable("REQ-905", "Email the receipt"), Proposal.Status.ACCEPTED, "REQ-404")));
        ask.questions = new ArrayList<>(List.of(question(1, "Which cards?", false), question(2, "Which currency?", true)));
        this.project.catalog(ask, accepted, unaccepted);
    }

    private Map<String, Object> decide(Map<String, Object> decisions) {
        Map<String, Object> arguments = new HashMap<>(decisions);
        arguments.put("id", "ASK-001");
        return this.project.ok("requirement_decide", arguments);
    }

    private Proposal row(long number) {
        return this.project.requirement("ASK-001").proposals.stream().filter(p -> p.number == number).findFirst()
            .orElseThrow();
    }

    @Test
    void anActionableRequirementSendsTheDecisionToItsAsk() {
        decomposed();
        assertThat(this.project.refused("requirement_decide", Map.of("id", "REQ-001")))
            .isEqualTo("REQ-001 is an actionable requirement, not an ask; decisions are recorded on the ask it derives "
                    + "from (ASK-001).");
    }

    @Test
    void answersAreRecordedBlockingQuestionsListFirstAndABlankAnswerLeavesOneOpen() {
        decomposed();
        List<?> open = (List<?>) decide(Map.of()).get("openQuestions");
        assertThat(open.stream().map(q -> ((Map<?, ?>) q).get("number")).toList()).isEqualTo(List.of(2, 1));
        Map<String, Object> answered = decide(Map.of("answers",
                List.of(Map.of("number", 1, "answer", " Visa "), Map.of("number", 2, "answer", " "))));
        assertThat(answered).containsEntry("written", true);
        assertThat(this.project.requirement("ASK-001").questions).extracting(q -> q.answer).containsExactly("Visa", null);
        assertThat(this.project.refused("requirement_decide",
                Map.of("id", "ASK-001", "answers", List.of(Map.of("number", 9, "answer", "x")))))
            .isEqualTo("ASK-001 has no question 9.");
        assertThat(this.project.refused("requirement_decide", Map.of("id", "ASK-001", "reject", List.of(Map.of()))))
            .isEqualTo("missing field `number`");
    }

    @Test
    void anAcceptanceAlreadyStandingIsKeptUnlessTheUserRaisesIt() {
        decomposed();
        decide(Map.of("accept", List.of(1)));
        assertThat(this.project.requirement("REQ-001").acceptance.by()).isEqualTo(Acceptance.By.AUTOMATIC);
        decide(Map.of("accept", List.of(1), "by", "user"));
        assertThat(this.project.requirement("REQ-001").acceptance.by()).isEqualTo(Acceptance.By.USER);
        decide(Map.of("accept", List.of(1), "by", "user"));
        assertThat(this.project.requirement("REQ-001").acceptance.by()).isEqualTo(Acceptance.By.USER);
        assertThat(decide(Map.of("accept", List.of(5), "by", "user")).get("accepted"))
            .isEqualTo(List.of("REQ-001", "REQ-003"));
        assertThat(this.project.requirement("REQ-003").title).isEqualTo("Email the receipt");
    }

    @Test
    void anAcceptedRowWhoseRequirementLostItsAcceptanceIsRestoredOnlyByTheUser() {
        Requirement unaccepted = child("REQ-001", "Pay by card", "ASK-001", null);
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001");
        Proposal named = proposal(1, unaccepted, Proposal.Status.ACCEPTED, "REQ-001");
        Proposal unnamed = proposal(2, actionable("REQ-902", "Show the receipt"), Proposal.Status.ACCEPTED, null);
        ask.proposals = new ArrayList<>(List.of(named, unnamed));
        this.project.catalog(ask, unaccepted);
        assertThat(decide(Map.of("accept", List.of(1, 2))).get("accepted")).isEqualTo(List.of("REQ-001"));
        assertThat(this.project.requirement("REQ-001").acceptance).isNull();
        decide(Map.of("accept", List.of(1), "by", "user"));
        assertThat(this.project.requirement("REQ-001").acceptance.by()).isEqualTo(Acceptance.By.USER);
    }

    @Test
    void theAutomaticKindAcceptsWhatTheReviewPassesAndNothingElse() {
        decomposed();
        decide(Map.of("accept", List.of(2, 4)));
        assertThat(this.project.requirement("REQ-002").acceptance.by()).isEqualTo(Acceptance.By.AUTOMATIC);
        assertThat(this.project.requirement("REQ-003").title).isEqualTo("Show the receipt");
        assertThat(row(4).requirement).isEqualTo("REQ-003");
        assertThat(this.project.refused("requirement_decide", Map.of("id", "ASK-001", "accept", List.of(3))))
            .startsWith("Proposal 3 of ASK-001 does not pass the review (REQ-004: user story is missing")
            .endsWith("so it cannot be accepted automatically. Revise it, or pass by=\"user\" with the user's approval.");
        assertThat(this.project.refused("requirement_decide", Map.of("id", "ASK-001", "confirmed", true)))
            .isEqualTo("Confirming that the accepted requirements cover ASK-001 is the user's decision; pass it with "
                    + "by=\"user\" once they have said so.");
        decide(Map.of("accept", List.of(3), "by", "user"));
        assertThat(this.project.requirement("REQ-004").title).isEqualTo("Store the card");
        assertThat(this.project.requirement("REQ-004").acceptance.by()).isEqualTo(Acceptance.By.USER);
    }

    @Test
    void eachKindOfDecisionIsAWriteAndNoDecisionWritesNothing() {
        decomposed();
        String before = this.project.read("requirements/requirements.json");
        assertThat(decide(Map.of())).containsEntry("written", false).containsEntry("file", "requirements/requirements.json");
        assertThat(this.project.read("requirements/requirements.json")).isEqualTo(before);
        assertThat(decide(Map.of("reject", List.of(Map.of("number", 3, "reason", "Out of scope")))))
            .containsEntry("written", true).containsEntry("rejected", List.of(3));
        assertThat(row(3).reason).isEqualTo("Out of scope");
        assertThat(decide(Map.of("exclude", List.of(Map.of("number", 2))))).containsEntry("excluded", List.of(2));
        assertThat(row(2).reason).isNull();
        assertThat(decide(Map.of("complete", true))).containsEntry("written", true);
        assertThat(this.project.requirement("ASK-001").decomposition.state).isEqualTo(Decomposition.State.COMPLETE);
        assertThat(decide(Map.of("complete", false))).containsEntry("written", true);
        assertThat(this.project.requirement("ASK-001").decomposition.state).isEqualTo(Decomposition.State.OPEN);
        assertThat(decide(Map.of("confirmed", false, "by", "user"))).containsEntry("written", true);
        assertThat(this.project.requirement("ASK-001").decomposition.confirmed).isFalse();
    }

    @Test
    void aReadyAskGoesToDeliveryAndAnInteractiveOneBackToTheWizard() {
        Requirement accepted = child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC);
        Requirement ready = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001");
        ready.proposals = new ArrayList<>(List.of(proposal(1, accepted, Proposal.Status.ACCEPTED, "REQ-001")));
        Requirement interactive = ask("ASK-002", Decomposition.Mode.INTERACTIVE);
        this.project.catalog(ready, accepted, interactive);
        assertThat(decide(Map.of("complete", true))).containsEntry("ready", true).doesNotContainKey("reasons")
            .containsEntry("nextStep", "ASK-001 is ready for implementation: run deliver via the harness ASK-001 to work "
                    + "its derived requirements, or get_requirement ASK-001 to read them.");
        Map<String, Object> wizard = this.project.ok("requirement_decide", Map.of("id", "ASK-002"));
        assertThat(wizard).containsEntry("mode", "interactive");
        assertThat((String) wizard.get("nextStep")).endsWith("Run requirement_ask ASK-002 with the user in the loop to "
                + "finish the review, or requirement_decide ASK-002 to record decisions directly.");
    }

    @Test
    void anAskWithNoDecompositionTakesNoStateAndReportsTheAutomaticMode() {
        Requirement bareAsk = ask("ASK-001", Decomposition.Mode.INTERACTIVE);
        bareAsk.decomposition = null;
        this.project.catalog(bareAsk);
        Map<String, Object> report = decide(Map.of("complete", true, "confirmed", true, "by", "user"));
        assertThat(report).containsEntry("mode", "automatic").containsEntry("written", true)
            .containsEntry("reasons", List.of("ASK-001 has no decomposition recorded"));
        assertThat(this.project.requirement("ASK-001").decomposition).isNull();
    }
}
