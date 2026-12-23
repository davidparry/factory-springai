package com.davidparry.factory.domain.delivery;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.delivery.DeliveryReview.Finding;
import com.davidparry.factory.domain.delivery.DevelopmentDraft.Blocker;
import com.davidparry.factory.domain.delivery.DevelopmentDraft.Edit;
import com.davidparry.factory.domain.delivery.DevelopmentDraft.Target;
import com.davidparry.factory.domain.testing.SpecRequirement;

import static com.davidparry.factory.domain.delivery.DeliveryFixtures.AFTER;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.EXISTING_TEST;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.NEW_SOURCE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.ORDER;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.ORDER_TEST;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.RECEIPT;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.RECEIPT_TEST;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.SCENARIO;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.SHOP_REQUIREMENT;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.SOURCE;
import static com.davidparry.factory.domain.delivery.DeliveryFixtures.TEST_FILE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeliveryChecksTest {

    private static final String EDIT_SCOPE = "unique source file in a reviewed unit";
    private static final String EDIT_COVERAGE = "cover every reviewed requirement";
    private static final String BLOCKER_REFERENCE = "name one reviewed artifact";
    private static final String FINDING_REFERENCE = "cite a changed file, one of its requirements and a reviewed RED test";
    private static final String REVIEW_COVERAGE = "evidence for every changed file and requirement";
    private static final String EXPLANATION = "The paid order now holds the amount calculated at checkout.";
    private static final Edit SHOP_EDIT = new Edit("shop", "core", SOURCE, AFTER, List.of(ORDER));
    private static final Edit BILLING_EDIT = new Edit("billing", "core", SOURCE, NEW_SOURCE, List.of(RECEIPT));
    private static final Finding SHOP_FINDING = finding(ORDER_TEST, EXPLANATION);
    private static final Finding BILLING_FINDING = new Finding("billing", RECEIPT, SOURCE, RECEIPT_TEST,
            "The receipt now carries the tax recorded on the order.");

    private final DeliveryBrief brief = DeliveryFixtures.brief();
    private final DeliveryEvidence evidence = DeliveryFixtures.evidence();

    @Test
    void editsCanUseTheSameRelativePathInSeparateReviewedCheckouts() {
        DeliveryChecks.draft(this.brief, draft(SHOP_EDIT, BILLING_EDIT));
    }

    @Test
    void changingTheSameFileTwiceInOneCheckoutIsAmbiguous() {
        Edit anotherVersion = new Edit("shop", "core", SOURCE, "class Tax {}", List.of(ORDER));

        rejects(EDIT_SCOPE, () -> DeliveryChecks.draft(this.brief, draft(SHOP_EDIT, anotherVersion, BILLING_EDIT)));
    }

    @Test
    void anEditNeedsAKnownUnitInTheSameCheckoutAsItsRedRun() {
        Edit unknown = new Edit("shop", "nonexistent", SOURCE, AFTER, List.of(ORDER));
        Edit unreviewed = new Edit("shop", "support", SOURCE, AFTER, List.of(ORDER));

        rejects(EDIT_SCOPE, () -> DeliveryChecks.draft(this.brief, draft(unknown, BILLING_EDIT)));
        rejects(EDIT_SCOPE, () -> DeliveryChecks.draft(this.brief, draft(unreviewed, BILLING_EDIT)));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = " \t")
    void anEditNeedsAPathAndReplacementContent(String missing) {
        Edit noPath = new Edit("shop", "core", missing, AFTER, List.of(ORDER));
        Edit noContent = new Edit("shop", "core", SOURCE, missing, List.of(ORDER));

        rejects(EDIT_SCOPE, () -> DeliveryChecks.draft(this.brief, draft(noPath, BILLING_EDIT)));
        rejects(EDIT_SCOPE, () -> DeliveryChecks.draft(this.brief, draft(noContent, BILLING_EDIT)));
    }

    @Test
    void everyEditMustServeAnApprovedRequirementInItsOwnCheckout() {
        Edit noRequirements = new Edit("shop", "core", SOURCE, AFTER, List.of());
        Edit wrongCheckout = new Edit("shop", "core", SOURCE, AFTER, List.of(ORDER, RECEIPT));

        rejects(EDIT_SCOPE, () -> DeliveryChecks.draft(this.brief, draft(noRequirements, BILLING_EDIT)));
        rejects("outside its checkout's approved delivery",
                () -> DeliveryChecks.draft(this.brief, draft(wrongCheckout, BILLING_EDIT)));
    }

    @Test
    void editsMustCoverEvenAnIdenticallyNamedRequirementInAnotherCheckout() {
        DeliveryBrief sharedId = this.brief.with(List.of(SHOP_REQUIREMENT,
                new SpecRequirement("billing", ORDER, "Copy receipt tax", List.of("Then the receipt shows the tax"))),
                this.brief.project(), this.brief.notes());
        Edit billing = new Edit("billing", "core", SOURCE, NEW_SOURCE, List.of(ORDER));

        rejects(EDIT_COVERAGE, () -> DeliveryChecks.draft(sharedId, draft()));
        rejects(EDIT_COVERAGE, () -> DeliveryChecks.draft(sharedId, draft(SHOP_EDIT)));
        DeliveryChecks.draft(sharedId, draft(SHOP_EDIT, billing));
    }

    @ParameterizedTest
    @MethodSource("reviewedArtifacts")
    void aBlockerMustNameTheReviewedArtifactInItsOwnCheckout(Target target, String ref) {
        String correction = "Explain how tax is rounded for partially paid orders.";

        DeliveryChecks.draft(this.brief, blocked(new Blocker(target, "shop", ref, correction)));
        rejects(BLOCKER_REFERENCE, () -> DeliveryChecks.draft(this.brief,
                blocked(new Blocker(target, "billing", ref, correction))));
        rejects(BLOCKER_REFERENCE, () -> DeliveryChecks.draft(this.brief,
                blocked(new Blocker(target, "shop", "unreviewed reference", correction))));
    }

    private static Stream<Arguments> reviewedArtifacts() {
        return Stream.of(Arguments.of(Target.REQUIREMENT, ORDER), Arguments.of(Target.SCENARIO, SCENARIO),
                Arguments.of(Target.TEST, TEST_FILE));
    }

    @Test
    void aBlockerNeedsACorrectionAndCannotIncludeEdits() {
        rejects(BLOCKER_REFERENCE, () -> DeliveryChecks.draft(this.brief,
                blocked(new Blocker(null, "shop", ORDER, "Clarify the calculation."))));
        rejects(BLOCKER_REFERENCE, () -> DeliveryChecks.draft(this.brief,
                blocked(new Blocker(Target.REQUIREMENT, "shop", ORDER, " \n"))));
        rejects("with no edits", () -> DeliveryChecks.draft(this.brief, new DevelopmentDraft(List.of(SHOP_EDIT),
                new Blocker(Target.REQUIREMENT, "shop", ORDER, "Clarify the calculation."), null)));
    }

    @Test
    void aRunMatchesOnlyTheUnitInItsOwnCheckout() {
        var red = this.brief.tests().runs().getFirst();
        var project = this.brief.project();

        assertThat(DeliveryChecks.same(red, project.target("shop", "core").orElseThrow())).isTrue();
        assertThat(DeliveryChecks.same(red, project.target("billing", "core").orElseThrow())).isFalse();
        assertThat(DeliveryChecks.same(red, project.target("shop", "support").orElseThrow())).isFalse();
    }

    @Test
    void approvingEvidenceMayCiteARedFailureOrErrorAndDistinguishesTheSamePathAcrossCheckouts() {
        DeliveryChecks.review(this.brief, this.evidence,
                new DeliveryReview(true, List.of(SHOP_FINDING, BILLING_FINDING)));
    }

    @Test
    void findingsMustCiteAnActualChangeAndOneOfItsOwnRequirements() {
        rejectsFinding(new Finding("warehouse", ORDER, SOURCE, ORDER_TEST, EXPLANATION));
        rejectsFinding(new Finding("shop", ORDER, TEST_FILE, ORDER_TEST, EXPLANATION));
        rejectsFinding(new Finding("shop", RECEIPT, SOURCE, ORDER_TEST, EXPLANATION));
    }

    @Test
    void neitherAnInventedNorAnAlreadyPassingTestCanBeCitedAsRed() {
        rejectsFinding(finding("TaxTest > invented", EXPLANATION));
        rejectsFinding(finding(EXISTING_TEST, EXPLANATION));
    }

    @Test
    void redEvidenceCannotBeBorrowedFromAnotherCheckoutOrUnit() {
        rejectsFinding(finding(RECEIPT_TEST, EXPLANATION));

        DeliveryEvidence supportEvidence = new DeliveryEvidence(this.evidence.fingerprint(), List.of(
                new DeliveryEvidence.Change("shop", "support", SOURCE, null, AFTER, List.of(ORDER))));
        rejects(FINDING_REFERENCE, () -> DeliveryChecks.review(this.brief, supportEvidence,
                new DeliveryReview(false, List.of(SHOP_FINDING))));
    }

    @Test
    void citingValidReferencesDoesNotSubstituteForAnExplanation() {
        rejectsFinding(finding(ORDER_TEST, " \t"));
    }

    @Test
    void aReviewMustReportAtLeastOneFindingButARejectionMayFocusOnOneIssue() {
        rejects(REVIEW_COVERAGE, () -> DeliveryChecks.review(this.brief, this.evidence,
                new DeliveryReview(false, List.of())));
        DeliveryChecks.review(this.brief, this.evidence, new DeliveryReview(false, List.of(
                finding(ORDER_TEST, "The order record has tax but the checkout flow never supplies it."))));
    }

    @Test
    void approvalCannotOmitARequirementEvenWhenItCoversEveryChangedFile() {
        SpecRequirement rounding = new SpecRequirement("shop", "REQ-3", "Round tax",
                List.of("Then tax is rounded to cents"));
        DeliveryBrief expanded = this.brief.with(List.of(SHOP_REQUIREMENT, this.brief.requirements().getLast(), rounding),
                this.brief.project(), this.brief.notes());
        DeliveryEvidence bothRequirementsOnSameFile = new DeliveryEvidence(this.evidence.fingerprint(), List.of(
                new DeliveryEvidence.Change("shop", "core", SOURCE, null, AFTER, List.of(ORDER, rounding.id())),
                this.evidence.changes().getLast()));

        rejects(REVIEW_COVERAGE, () -> DeliveryChecks.review(expanded, bothRequirementsOnSameFile,
                new DeliveryReview(true, List.of(SHOP_FINDING, BILLING_FINDING))));
    }

    @Test
    void approvalCannotOmitAChangedFileEvenWhenItCoversEveryRequirement() {
        DeliveryEvidence extraSource = new DeliveryEvidence(this.evidence.fingerprint(), List.of(
                this.evidence.changes().getFirst(), this.evidence.changes().getLast(),
                new DeliveryEvidence.Change("shop", "core", "core/src/main/java/Rounding.java", null,
                        "class Rounding {}", List.of(ORDER))));

        rejects(REVIEW_COVERAGE, () -> DeliveryChecks.review(this.brief, extraSource,
                new DeliveryReview(true, List.of(SHOP_FINDING, BILLING_FINDING))));
    }

    private static Finding finding(String test, String explanation) {
        return new Finding("shop", ORDER, SOURCE, test, explanation);
    }

    private static DevelopmentDraft draft(Edit... edits) {
        return new DevelopmentDraft(List.of(edits), null, null);
    }

    private static DevelopmentDraft blocked(Blocker blocker) {
        return new DevelopmentDraft(List.of(), blocker, null);
    }

    private void rejectsFinding(Finding finding) {
        rejects(FINDING_REFERENCE, () -> DeliveryChecks.review(this.brief, this.evidence,
                new DeliveryReview(true, List.of(finding, BILLING_FINDING))));
    }

    private static void rejects(String diagnostic, Runnable check) {
        var failure = assertThrows(StepFailureException.class, check::run).failure();

        assertThat(failure).isInstanceOf(StepFailure.Semantic.class);
        assertThat(failure.is(ReasonCode.SCHEMA_INVALID)).isTrue();
        assertThat(failure.detail()).contains(diagnostic);
    }
}
