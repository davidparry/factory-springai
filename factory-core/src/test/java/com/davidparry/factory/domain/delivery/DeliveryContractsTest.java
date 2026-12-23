package com.davidparry.factory.domain.delivery;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.testing.TestRun;

import static com.davidparry.factory.domain.delivery.DeliveryFixtures.AFTER;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.BEFORE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.CANDIDATE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.NEW_SOURCE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.ORDER;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.ORDER_TEST;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.SOURCE;
import static org.assertj.core.api.Assertions.assertThat;

class DeliveryContractsTest {

    @Test
    void aBlockerProposalCanOmitEditsAndAnUnscopedEditHasNoRequirementIds() {
        var blocker = new DevelopmentDraft.Blocker(DevelopmentDraft.Target.REQUIREMENT, "shop", ORDER,
                "Specify how to round fractional cents.");
        var draft = new DevelopmentDraft(null, blocker, null);
        var edit = new DevelopmentDraft.Edit("shop", "core", SOURCE, AFTER, null);

        assertThat(draft.blocker()).isEqualTo(blocker);
        assertThat(draft.edits()).isEmpty();
        assertThat(draft.evidence()).isNull();
        assertThat(edit.requirementIds()).isEmpty();
    }

    @Test
    void aDraftKeepsTheProposedReplacementsAndTheirScopeWhenAssemblyListsChange() {
        List<String> requirementIds = new ArrayList<>(List.of(ORDER));
        var edit = new DevelopmentDraft.Edit("shop", "core", SOURCE, AFTER, requirementIds);
        List<DevelopmentDraft.Edit> edits = new ArrayList<>(List.of(edit));
        var draft = new DevelopmentDraft(edits, null, null);

        edits.clear();
        requirementIds.clear();

        assertThat(draft.edits()).containsExactly(edit);
        assertThat(draft.edits().getFirst().requirementIds()).containsExactly(ORDER);
    }

    @Test
    void evidenceKeepsTheObservedChangesAndTheirScopeDistinguishingNewAndModifiedFiles() {
        List<String> requirementIds = new ArrayList<>(List.of(ORDER));
        var modified = new DeliveryEvidence.Change("shop", "core", SOURCE, BEFORE, AFTER, requirementIds);
        var created = new DeliveryEvidence.Change("shop", "core", "core/src/main/java/ReceiptTax.java", null,
                NEW_SOURCE, List.of(ORDER));
        List<DeliveryEvidence.Change> changes = new ArrayList<>(List.of(modified, created));
        var evidence = new DeliveryEvidence(CANDIDATE, changes);

        changes.clear();
        requirementIds.clear();

        assertThat(evidence.fingerprint()).isEqualTo(CANDIDATE);
        assertThat(evidence.changes()).containsExactly(modified, created);
        assertThat(modified.before()).isEqualTo(BEFORE);
        assertThat(modified.after()).isEqualTo(AFTER);
        assertThat(modified.requirementIds()).containsExactly(ORDER);
        assertThat(created.before()).isNull();
        assertThat(created.after()).isEqualTo(NEW_SOURCE);
    }

    @Test
    void aReviewKeepsItsFindingsAndTreatsAnOmittedListAsNoEvidence() {
        var finding = new DeliveryReview.Finding("shop", ORDER, SOURCE, ORDER_TEST,
                "The change uses zero even when the order is taxable.");
        List<DeliveryReview.Finding> findings = new ArrayList<>(List.of(finding));
        var rejection = new DeliveryReview(false, findings);

        findings.clear();

        assertThat(rejection.approved()).isFalse();
        assertThat(rejection.findings()).containsExactly(finding);
        assertThat(new DeliveryReview(true, null).findings()).isEmpty();
    }

    @Test
    void buildEvidenceRetainsItsObservedRunsAndProblems() {
        TestRun run = TestRun.unverified("shop", "core", TestRun.BUILD, List.of("runs are disabled"));
        List<TestRun> runs = new ArrayList<>(List.of(run));
        List<String> problems = new ArrayList<>(List.of(run.summary()));
        var build = new DeliveryBuild(CANDIDATE, DeliveryBuild.Status.UNVERIFIED, runs, problems);

        runs.clear();
        problems.clear();

        assertThat(build.runs()).containsExactly(run);
        assertThat(build.problems()).containsExactly(run.summary());
    }

    @Test
    void aHumanRevisionNamesTheRequirementAndQuotesTheReplacementCriteriaInOrder() {
        List<String> criteria = new ArrayList<>(List.of("Given an order with fractional tax",
                "When the customer pays", "Then retain the tax rounded to cents"));
        var revision = new RequirementRevision("decision-42", "shop", ORDER, criteria);

        criteria.set(2, "Then discard the tax");
        criteria.clear();

        assertThat(revision.request()).isEqualTo("decision-42");
        assertThat(revision.criteria()).containsExactly("Given an order with fractional tax", "When the customer pays",
                "Then retain the tax rounded to cents");
        assertThat(revision.instruction()).isEqualTo("""
                The person replaced the criteria of shop REQ-1 with:
                Given an order with fractional tax
                When the customer pays
                Then retain the tax rounded to cents
                Use these criteria where the original story disagrees.""");
    }
}
