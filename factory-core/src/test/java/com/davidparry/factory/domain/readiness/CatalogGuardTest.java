package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.CatalogDraft.Criterion;
import com.davidparry.factory.domain.readiness.CatalogDraft.Kind;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final String AUDITED = "Given a refund, when it is stored, then it is audited";

    private static final String LOGGED = "Given a refund, when it is stored, then it is logged";

    private static final String EUR = "Given a cart, when it is paid, then the charge is in EUR";

    private static final String EMAILED = "Given a charge, when it succeeds, then the receipt is emailed";

    private static final String EXPIRES = "Given a gift card, when a year passes, then it expires";

    private static final String ADOPT = "As a customer, I want to adopt a pet that is already in the catalog, so "
            + "that the store records that adoption.";

    private static final String ACCEPTED = "Given a pet named \"Fido\" is in the catalog, when a customer adopts "
            + "\"Fido\", then the adoption is accepted.";

    private static final String REFUSED = "Given no pet named \"Fido\" is in the catalog, when a customer adopts "
            + "\"Fido\", then the adoption is refused.";

    private static final String ADOPTION = ADOPT + "\n\n" + ACCEPTED + "\n" + REFUSED;

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final CatalogGuard guard = new CatalogGuard();

    @Test
    void aReadyStoryNeedsACriterionAndEveryCriterionNeedsText() {
        rejected(() -> this.guard.verify(new CatalogDraft(List.of())),
                "a READY story needs at least one criterion, or an overlap for each behavior the catalog already holds");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1", AUDITED),
                new Criterion("AC-2", "  ")))), "AC-2 has no text");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion(null, null)))), "AC-1 has no text");
        assertThatThrownBy(() -> this.guard.verify(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void twoCriteriaPostedUnderOneIdAreRefusedEvenWhenThePositionGaveIt() {
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("REQ-1", AUDITED),
                new Criterion(" REQ-1 ", LOGGED)))),
                "REQ-1 is the id of more than one criterion; give each its own");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-2", AUDITED),
                new Criterion("", LOGGED)))),
                "AC-2 is the id of more than one criterion; give each its own");
    }

    @Test
    void eachScenarioOfACriterionNamesAGivenAWhenAndAThen() {
        CatalogDraft story = new CatalogDraft(List.of(new Criterion("AC-1", """
                As a clerk, I want each refund audited, so that the books close.
                Given a refund
                When it is stored.
                Then it is audited
                """)));

        assertThat(this.guard.verify(story)).isSameAs(story);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1", "Refunds are audited.")))),
                "AC-1 scenario 1 does not name a Given, a When and a Then, which the spec server requires of each");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1", AUDITED + """

                Scenario: a refund that is logged
                When it is stored, then it is logged
                """)))),
                "AC-1 scenario 2 does not name a Given, a When and a Then, which the spec server requires of each");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1",
                "As a clerk, I want each refund audited, so that the books close. Given a refund, when it is stored, "
                        + "then it is audited")))),
                "AC-1 states no scenario apart from its story; put each scenario on a line of its own, written Given,"
                        + " When, Then");
    }

    @Test
    void aScenarioIsStatedOnceInTheReplyWhateverItsCaseOrPunctuation() {
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1", AUDITED),
                new Criterion("AC-2", "given a refund when it is stored then it is AUDITED.")))),
                "AC-2 repeats a scenario AC-1 states; state each behavior once");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1", AUDITED + "\n" + AUDITED)))),
                "AC-1 states one scenario twice; state each behavior once");
    }

    @Test
    void aCriterionThatNamesAnIdTheBoardDefinesRefinesThatCriterion() {
        requirements("Archive dormant accounts.\nAC-1: Given an account, when a night passes, then a dormant one is"
                + " archived");
        CatalogDraft refined = new CatalogDraft(List.of(new Criterion("AC-1",
                "Given an account with no sign-in for 365 days, when a night passes, then it is archived")));

        assertThat(this.guard.verify(refined, board())).isSameAs(refined);
    }

    @Test
    void aNumberedCriterionMayRepeatTheBoardsTextButNotTakeItsIdForOtherText() {
        requirements("Charge the card.\nAC-1: " + EUR + "\n- AC-2) " + EMAILED);
        CatalogDraft same = new CatalogDraft(List.of(new Criterion(null, EUR)));
        CatalogDraft fresh = new CatalogDraft(List.of(new Criterion("AC-1", EUR), new Criterion("AC-2", EMAILED),
                new Criterion(null, AUDITED)));

        assertThat(this.guard.verify(same, board())).isSameAs(same);
        assertThat(this.guard.verify(fresh, board())).isSameAs(fresh);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(new Criterion("AC-1", EUR),
                new Criterion(" ", "Given a charge, when it succeeds, then the receipt is texted"))), board()),
                "AC-2 already names other text in the requirements; give this criterion its own id");
    }

    @Test
    void aBoardWithoutRequirementsLeavesNothingToCollideWith() {
        CatalogDraft draft = new CatalogDraft(List.of(new Criterion(null, AUDITED)));

        assertThat(this.guard.verify(draft, board())).isSameAs(draft);
        assertThatThrownBy(() -> this.guard.verify(draft, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void aScenarioTheCatalogAlreadyHeldIsAnOverlapAndNotACriterion() {
        CatalogGuard known = new CatalogGuard(board -> List.of(giftCards(), new SpecDocument.Entry("ASK-001",
                "Gift cards", "requirements/requirements.json", true, "fed", List.of())));
        CatalogDraft restated = new CatalogDraft(List.of(new Criterion("AC-1", AUDITED),
                new Criterion("AC-2", "Given a gift card; when a year passes; then it expires.")));

        rejected(() -> known.verify(restated, board()), "AC-2 states a scenario REQ-004 already holds; report it as"
                + " a DUPLICATE overlap with REQ-004 instead of a criterion");
        CatalogDraft reported = new CatalogDraft(List.of(new Criterion("AC-1", AUDITED)),
                List.of(overlap("REQ-004", Kind.DUPLICATE, "Gift cards expire after a year.")));
        assertThat(known.verify(reported, board()).overlaps()).extracting(CatalogDraft.Overlap::title)
                .containsExactly("Gift card expiry");
    }

    @Test
    void anOverlapNamesTheRequirementItCollidesWithHowAndWhatTheRequestSays() {
        CatalogDraft onlyOverlaps = new CatalogDraft(List.of(), List.of(overlap("REQ-004", Kind.DUPLICATE,
                "Gift cards are sold.")));

        assertThat(this.guard.verify(onlyOverlaps)).as("every behavior was already in the catalog")
                .isSameAs(onlyOverlaps);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap(" ", Kind.DUPLICATE, "x")))),
                "an overlap names no requirement; give the id of the requirement it repeats or contradicts");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap(null, Kind.DUPLICATE, "x")))),
                "an overlap names no requirement; give the id of the requirement it repeats or contradicts");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap(" REQ-004 ", null, "x")))),
                "the overlap with REQ-004 is neither DUPLICATE nor CONFLICT");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap("REQ-004", Kind.CONFLICT, " ")))),
                "the overlap with REQ-004 does not say what the request asks");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap("REQ-004", Kind.CONFLICT, null)))),
                "the overlap with REQ-004 does not say what the request asks");
    }

    @Test
    void anOverlapIsGivenTheTitleAndFileOfARequirementThatWasThereWhenTheStepBegan() {
        CatalogGuard known = new CatalogGuard(board -> List.of(giftCards(), new SpecDocument.Entry("REQ-004", "Later",
                "requirements/requirements.json", false, "def", List.of())));
        CatalogDraft draft = new CatalogDraft(List.of(new Criterion(null, AUDITED)),
                List.of(new CatalogDraft.Overlap(" REQ-004 ", Kind.CONFLICT, " Gift cards never expire. ", "guessed",
                        "requirements/requirements.json")));

        CatalogDraft checked = known.verify(draft, board());

        assertThat(checked.criteria()).isEqualTo(draft.criteria());
        assertThat(checked.overlaps()).containsExactly(new CatalogDraft.Overlap("REQ-004", Kind.CONFLICT,
                "Gift cards never expire.", "Gift card expiry", "requirements/gift-cards.json"));
        rejected(() -> known.verify(new CatalogDraft(List.of(), List.of(overlap("REQ-009", Kind.DUPLICATE,
                "Refunds are audited."))), board()), "REQ-009 was not in the catalog when this step began, which "
                        + "held REQ-004; an overlap names a requirement list_requirements showed before anything was "
                        + "written");
        CatalogDraft writtenThisStep = new CatalogDraft(List.of(new Criterion(null, AUDITED)),
                List.of(overlap("REQ-005", Kind.DUPLICATE, "Refunds are audited.")));
        rejected(() -> known.verify(writtenThisStep, board()), "REQ-005 was not in the catalog when this step "
                + "began, which held REQ-004; an overlap names a requirement list_requirements showed before anything "
                + "was written");
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap("REQ-004", Kind.DUPLICATE,
                "Gift cards are sold."))), board()), "REQ-004 was not in the catalog when this step began, which "
                        + "held no requirement; an overlap names a requirement list_requirements showed before "
                        + "anything was written");
        assertThatThrownBy(() -> new CatalogGuard(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void anOverlapWithARequirementTheCatalogLacksIsToldTheFirstTenItHeld() {
        CatalogGuard large = new CatalogGuard(board -> java.util.stream.IntStream.rangeClosed(1, 12)
                .mapToObj(n -> new SpecDocument.Entry("REQ-%03d".formatted(13 - n), "Rule " + n,
                        "requirements/requirements.json", false, "h" + n, List.of()))
                .toList());

        rejected(() -> large.verify(new CatalogDraft(List.of(), List.of(overlap("REQ-099", Kind.CONFLICT,
                "Refunds are audited."))), board()), "REQ-099 was not in the catalog when this step began, which "
                        + "held REQ-001, REQ-002, REQ-003, REQ-004, REQ-005, REQ-006, REQ-007, REQ-008, REQ-009, "
                        + "REQ-010 and 2 more; an overlap names a requirement list_requirements showed before anything "
                        + "was written");
    }

    @Test
    void anOverlapThatNamesTheRequestItselfIsLeftOutWhenTheCriteriaStateEachOfItsScenarios() {
        requirements(ADOPTION);
        Criterion adoption = new Criterion(null, ADOPTION.replace("\n\n", "\n"));
        CatalogDraft draft = new CatalogDraft(List.of(adoption), List.of(
                overlap(ADOPTION.replace("\n\n", "\n"), Kind.DUPLICATE, "Adopt a pet that is in the catalog."),
                overlap(" " + ADOPT.toUpperCase(Locale.ROOT) + " ", Kind.DUPLICATE, REFUSED.replace("\"", "")),
                overlap(ACCEPTED, Kind.DUPLICATE, "Adopt Fido.")));

        assertThat(this.guard.verify(draft, board())).isEqualTo(new CatalogDraft(List.of(adoption)));
        CatalogGuard known = new CatalogGuard(board -> List.of(giftCards()));
        CatalogDraft mixed = new CatalogDraft(List.of(adoption), List.of(overlap(ADOPTION, Kind.DUPLICATE,
                "Adopt a pet."), overlap("REQ-004", Kind.CONFLICT, "Gift cards never expire.")));
        assertThat(known.verify(mixed, board()).overlaps()).extracting(CatalogDraft.Overlap::requirement)
                .containsExactly("REQ-004");
    }

    @Test
    void anOverlapThatNamesTheRequestItselfIsRefusedUnlessTheCriteriaStateEachOfItsScenarios() {
        requirements(ADOPTION);
        String itself = "an overlap names the request itself, not a requirement the catalog held when this step "
                + "began; write each of its behaviors as a criterion";
        Criterion accepted = new Criterion(null, ADOPT + "\n" + ACCEPTED);

        rejected(() -> this.guard.verify(new CatalogDraft(List.of(accepted), List.of(overlap(REFUSED, Kind.DUPLICATE,
                "Refuse the adoption."))), board()), itself);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(accepted), List.of(overlap(ADOPTION,
                Kind.DUPLICATE, "Adopt a pet."))), board()), itself);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(accepted), List.of(overlap(ADOPT, Kind.DUPLICATE,
                "Adopt a pet."))), board()), itself);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(), List.of(overlap(ADOPTION, Kind.DUPLICATE,
                "Adopt a pet."))), board()), itself);
        rejected(() -> this.guard.verify(new CatalogDraft(List.of(accepted), List.of(overlap("Adopt Fido",
                Kind.DUPLICATE, "Adopt a pet."))), board()), "Adopt Fido was not in the catalog when this step "
                        + "began, which held no requirement; an overlap names a requirement list_requirements showed "
                        + "before anything was written");
    }

    private static SpecDocument.Entry giftCards() {
        return new SpecDocument.Entry("REQ-004", "Gift card expiry", "requirements/gift-cards.json", false, "abc",
                List.of(EXPIRES));
    }

    private static CatalogDraft.Overlap overlap(String requirement, Kind kind, String request) {
        return new CatalogDraft.Overlap(requirement, kind, request, "", "");
    }

    private static void rejected(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, String detail) {
        assertThatThrownBy(call).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }

    private void requirements(String text) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, text)));
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }
}
