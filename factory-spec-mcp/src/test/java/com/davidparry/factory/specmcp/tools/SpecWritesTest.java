package com.davidparry.factory.specmcp.tools;

import java.nio.file.Path;
import java.util.ArrayList;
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
import static com.davidparry.factory.specmcp.tools.Project.criterion;
import static com.davidparry.factory.specmcp.tools.Project.proposal;
import static org.assertj.core.api.Assertions.assertThat;

class SpecWritesTest {

    @TempDir
    Path dir;

    Project project;

    @BeforeEach
    void project() {
        this.project = new Project(this.dir);
    }

    @Test
    void anAskCanBeTitledAndToldInTheUsersOwnWords() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        Map<String, Object> report = this.project.ok("requirement_create", Map.of("request", "Shoppers pay by voucher.",
                "title", "Voucher payments", "story", "As a shopper, I want vouchers, so that I can pay."));
        assertThat(report).containsEntry("id", "ASK-001").containsEntry("title", "Voucher payments");
        assertThat(this.project.requirement("ASK-001").story).isEqualTo("As a shopper, I want vouchers, so that I can pay.");
    }

    @Test
    void aTitleAlreadyInTheCatalogDrawsAWarning() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        Map<String, Object> report = this.project.ok("requirement_create", Map.of("title", "PAY BY CARD",
                "story", Project.STORY, "acceptance_criteria", List.of(criterion("REQ-002"))));
        assertThat(report).containsEntry("nextStep", "Warning: REQ-002 looks similar to REQ-001 (Pay by card).  "
                + "Add the @REQ-002 scenario with scenario_add.");
    }

    @Test
    void anAsksRequestIsKeptUnlessNewWordsReplaceIt() {
        this.project.catalog(ask("ASK-001", Decomposition.Mode.AUTOMATIC));
        assertThat(this.project.refused("requirement_update", Map.of("id", "ASK-001", "request", " ")))
            .isEqualTo("ASK-001 must keep its request text - give --request the new words.");
        this.project.ok("requirement_update", Map.of("id", "ASK-001", "request", "Shoppers pay for their order by card."));
        assertThat(this.project.requirement("ASK-001").title).isEqualTo("Shoppers pay for their order by card");
        this.project.ok("requirement_update", Map.of("id", "ASK-001", "request", "Shoppers pay by voucher.", "title", "Vouchers"));
        Requirement retitled = this.project.requirement("ASK-001");
        assertThat(retitled.title).isEqualTo("Vouchers");
        assertThat(retitled.story).isEqualTo("As a requester, I want \"Shoppers pay by voucher\" so that every requirement "
                + "derived from it is delivered.");
        this.project.ok("requirement_update", Map.of("id", "ASK-001", "request", "Shoppers pay in cash.", "story", Project.STORY));
        Requirement retold = this.project.requirement("ASK-001");
        assertThat(retold.title).isEqualTo("Shoppers pay in cash");
        assertThat(retold.story).isEqualTo(Project.STORY);
        assertThat(this.project.refused("requirement_update", Map.of("id", "ASK-001", "parent", "ASK-002")))
            .isEqualTo("ASK-001 is an ask, and asks derive requirements rather than hang under one.");
    }

    @Test
    void anActionableRequirementTakesNewCriteria() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        this.project.ok("requirement_reword", Map.of("id", "REQ-001", "acceptance_criteria", List.of(criterion("card"))));
        assertThat(this.project.requirement("REQ-001").acceptanceCriteria).containsExactly(criterion("card"));
    }

    @Test
    void unlinkingFromSomethingThatIsNotAnAskOrIsGoneTouchesNoAsk() {
        Requirement underActionable = actionable("REQ-002", "Refund");
        underActionable.parent = "REQ-001";
        Requirement underMissing = actionable("REQ-003", "Ship");
        underMissing.parent = "ASK-404";
        Requirement unproposed = child("REQ-004", "Track", "ASK-001", Acceptance.By.AUTOMATIC);
        this.project.catalog(actionable("REQ-001", "Pay by card"), underActionable, underMissing,
                ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-004"), unproposed);
        for (String id : List.of("REQ-002", "REQ-003", "REQ-004")) {
            assertThat(this.project.ok("requirement_update", Map.of("id", id, "unlink", true)))
                .containsEntry("nextStep", "Add the @" + id + " scenario with scenario_add.");
            assertThat(this.project.requirement(id).parent).isNull();
        }
        assertThat(this.project.requirement("ASK-001").derived).isEmpty();
        assertThat(this.project.requirement("ASK-001").proposals).isEmpty();
    }

    @Test
    void aChildRewordedToTheSameWordsKeepsItsAcceptance() {
        Requirement child = child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC);
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001");
        ask.proposals = new ArrayList<>(List.of(proposal(1, child, Proposal.Status.ACCEPTED, "REQ-001")));
        this.project.catalog(ask, child);
        assertThat(this.project.ok("requirement_reword", Map.of("id", "REQ-001", "title", "Pay by card")))
            .containsEntry("nextStep", "Add the @REQ-001 scenario with scenario_add.");
        assertThat(this.project.requirement("REQ-001").acceptance).isNotNull();
    }

    @Test
    void aChildRewordedSinceItWasAcceptedWaitsForANewDecision() {
        Requirement child = child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC);
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001");
        ask.proposals = new ArrayList<>(List.of(proposal(1, child, Proposal.Status.ACCEPTED, "REQ-001")));
        this.project.catalog(ask, child);
        assertThat(this.project.ok("requirement_reword", Map.of("id", "REQ-001", "title", "Pay by debit card")))
            .containsEntry("nextStep", "REQ-001 was reworded since it was accepted, so its acceptance is withdrawn and "
                    + "ASK-001 is not ready until it is accepted again (requirement_decide ASK-001). "
                    + "Add the @REQ-001 scenario with scenario_add.");
        assertThat(this.project.requirement("REQ-001").acceptance).isNull();
    }

    @Test
    void aChildPlacedUnderItsBareTitleTakesThatProposalsRow() {
        Requirement ask = ask("ASK-001", Decomposition.Mode.AUTOMATIC);
        ask.proposals = new ArrayList<>(List.of(bare(1, "Refund"), bare(4, "Refund the card")));
        this.project.catalog(ask);
        this.project.ok("requirement_create", Map.of("title", "Refund the card", "story", Project.STORY,
                "acceptance_criteria", List.of(criterion("refund")), "parent", "ASK-001"));
        Requirement settled = this.project.requirement("ASK-001");
        assertThat(settled.proposals).extracting(p -> p.number).containsExactly(1L, 4L);
        assertThat(settled.proposals.get(1).requirement).isEqualTo("REQ-001");
        assertThat(settled.proposals.get(1).status).isEqualTo(Proposal.Status.ACCEPTED);
    }

    @Test
    void theUserMayAcceptAChildTheRulesBlockAndTheAutomaticKindMayNot() {
        this.project.catalog(actionable("REQ-001", "Pay by card"), ask("ASK-001", Decomposition.Mode.AUTOMATIC));
        Map<String, Object> users = this.project.ok("requirement_create", Map.of("title", "Pay by card", "story", Project.STORY,
                "acceptance_criteria", List.of(criterion("user")), "parent", "ASK-001", "by", "user"));
        assertThat((String) users.get("nextStep")).startsWith("Warning: REQ-002 looks similar to REQ-001 (Pay by card). ")
            .doesNotContain("not accepted");
        assertThat(this.project.requirement("REQ-002").acceptance.by()).isEqualTo(Acceptance.By.USER);
        Map<String, Object> automatic = this.project.ok("requirement_create", Map.of("title", "Pay by card",
                "story", Project.STORY, "acceptance_criteria", List.of(criterion("auto")), "parent", "ASK-001", "by", " "));
        assertThat((String) automatic.get("nextStep")).contains("REQ-003 is linked to ASK-001 but not accepted: "
                + "duplicates REQ-001: the same title; duplicates REQ-002: the same title; conflicts with proposal 1: "
                + "the same title with different criteria. Decide on it with requirement_decide ASK-001.");
        assertThat(this.project.requirement("REQ-003").acceptance).isNull();
    }

    @Test
    void aChildRewordedUnderAnAskThatHasNoRowForItJoinsUnaccepted() {
        Requirement child = child("REQ-001", "Pay by card", "ASK-001", Acceptance.By.AUTOMATIC);
        this.project.catalog(ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-001"), child);
        assertThat(this.project.ok("requirement_reword", Map.of("id", "REQ-001", "story", Project.STORY)))
            .containsEntry("nextStep", "Add the @REQ-001 scenario with scenario_add.");
        assertThat(this.project.requirement("REQ-001").acceptance).isNull();
        assertThat(this.project.requirement("ASK-001").proposals).singleElement()
            .satisfies(p -> assertThat(p.status).isEqualTo(Proposal.Status.PENDING));
    }

    @Test
    void anAskWithoutChildrenIsDeletedAndAChildsFeatureFileIsNamed() {
        Requirement scenario = actionable("REQ-001", "Pay by card");
        scenario.featureFile = "features/pay.feature";
        this.project.catalog(ask("ASK-001", Decomposition.Mode.AUTOMATIC), scenario);
        assertThat(this.project.ok("requirement_delete", Map.of("id", "ASK-001")))
            .containsEntry("removed", List.of("ASK-001"))
            .containsEntry("nextStep", "Run validate_spec to confirm the catalog still holds together.");
        assertThat(this.project.ok("requirement_delete", Map.of("id", "REQ-001"))).containsEntry("nextStep",
                "Scenarios tagged @REQ-001 still exist in features/pay.feature; remove or retag them.");
    }

    @Test
    void aChildWhoseAskIsGoneOrHoldsNoRowForItIsDeletedPlainly() {
        Requirement orphan = actionable("REQ-001", "Pay by card");
        orphan.parent = "ASK-404";
        Requirement unproposed = child("REQ-002", "Refund", "ASK-001", Acceptance.By.AUTOMATIC);
        this.project.catalog(orphan, ask("ASK-001", Decomposition.Mode.AUTOMATIC, "REQ-002"), unproposed);
        assertThat(this.project.ok("requirement_delete", Map.of("id", "REQ-001"))).doesNotContainKey("parent");
        assertThat(this.project.ok("requirement_delete", Map.of("id", "REQ-002"))).containsEntry("parent", "ASK-001");
        assertThat(this.project.requirement("ASK-001").derived).isEmpty();
    }

    @Test
    void anIncludeIsRefusedWhenItEscapesIsNotJsonOrComesFromOutsideTheCatalog() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        assertThat(this.project.refused("include_add", Map.of("path", "../outside.json")))
            .isEqualTo("../outside.json escapes the spec directory - keep every spec file under it.");
        assertThat(this.project.refused("include_add", Map.of("path", "requirements/notes.txt")))
            .isEqualTo("requirements/notes.txt is not a .json file - includes name requirement spec files.");
        assertThat(this.project.refused("include_add", Map.of("path", "requirements/a.json", "from", "requirements/nope.json")))
            .isEqualTo("requirements/nope.json is not part of the spec catalog. Run list_requirements to see where "
                    + "requirements live, or include it first.");
    }

    @Test
    void anIncludeIsWrittenRelativeToTheDocumentListingItAndAdoptsAFileAlreadyThere() {
        this.project.catalog(actionable("REQ-001", "Pay by card"));
        assertThat(this.project.ok("include_add", Map.of("path", "requirements/teams/cards.json")))
            .containsEntry("created", true).containsEntry("written", true);
        this.project.text("requirements/refunds.json", "{\n  \"requirements\": []\n}\n");
        assertThat(this.project.ok("include_add", Map.of("path", "requirements/refunds.json", "from", "requirements/teams/cards.json")))
            .containsEntry("file", "requirements/refunds.json").containsEntry("parent", "requirements/teams/cards.json")
            .containsEntry("created", false).containsEntry("written", true)
            .containsEntry("nextStep", "Draft into it with requirement_create and file.");
        assertThat(this.project.read("requirements/teams/cards.json")).contains("\"../refunds.json\"");
        assertThat(this.project.ok("include_add", Map.of("path", "refunds.json"))).containsEntry("created", false)
            .containsEntry("written", false)
            .containsEntry("nextStep", "requirements/refunds.json is already part of the spec catalog.");
    }
}
