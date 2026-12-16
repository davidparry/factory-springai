package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.OutputGuard.Checked;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReadinessGuardTest {

    private static final WorkId WORK = new WorkId("REQ-9");

    private static final String REPOSITORY = "https://github.com/davidparry/petstore-factory";

    private static final String CONTRADICTORY = """
            REQ-9: Refund window
            Repository: https://github.com/davidparry/petstore-factory
            AC-1: A card payment can be refunded within 30 days of the payment.
            AC-2: A card payment can be refunded within 14 days of the payment.
            """;

    private final ReadinessGuard guard = new ReadinessGuard();

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    @Test
    void readyWithACitationPassesThrough() {
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));
        assertThat(this.guard.verify(verdict)).isEqualTo(verdict);
    }

    @Test
    void readyWithoutACitationIsDowngraded() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), List.of(),
                "looks fine");
        ReadinessVerdict verified = this.guard.verify(verdict);
        assertThat(verified.status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(verified.missing()).contains("cited acceptance criterion");
        assertThat(verified.criteriaChecklist()).isEmpty();
    }

    @Test
    void needsClarificationIsLeftAlone() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4, List.of("scope"),
                List.of(), "vague");
        assertThat(this.guard.verify(verdict)).isEqualTo(verdict);
        assertThat(this.guard.check(verdict, board(CONTRADICTORY)))
                .as("only READY is checked against the criteria").isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void aVerdictWithoutAStatusIsLeftForThePolicy() {
        ReadinessVerdict verdict = new ReadinessVerdict(null, 0.4, List.of(), List.of(), "no status");
        assertThat(this.guard.verify(verdict)).isEqualTo(verdict);
    }

    @Test
    void theCitationRuleIsNamedWhenItDowngrades() {
        Checked<ReadinessVerdict> checked = this.guard.check(ready(List.of("cited acceptance criterion"), List.of()),
                board("AC-1: Refunds are audited. " + REPOSITORY));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).as("listed once").containsExactly("cited acceptance criterion");
        assertThat(checked.corrections()).containsExactly(ReasonCode.READY_WITHOUT_CITATION);
    }

    @Test
    void readyWithoutARepositoryAsksForOneFirst() {
        Checked<ReadinessVerdict> checked = this.guard.check(
                ready(List.of("retention period", "  ", ReadinessGuard.REPOSITORY_MISSING), List.of("AC-1")),
                board("AC-1: Refunds are audited."));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly(ReadinessGuard.REPOSITORY_MISSING, "retention period");
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_REQUIRED);
    }

    @Test
    void aClarificationWithoutARepositoryKeepsItsBusinessQuestion() {
        Checked<ReadinessVerdict> checked = this.guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION,
                0.4, List.of("retention period"), List.of(), "no repository"), board("AC-1: Refunds are audited."));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly(ReadinessGuard.REPOSITORY_MISSING, "retention period");
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_REQUIRED);
    }

    @Test
    void aClarificationThatAlreadyAsksForTheRepositoryIsUnchanged() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4,
                List.of(ReadinessGuard.REPOSITORY_MISSING), List.of(), "no repository");

        assertThat(this.guard.check(verdict, board("AC-1: Refunds are audited.")))
                .isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void aMappedProjectSatisfiesTheRepositoryQuestion() {
        ReadinessGuard guard = new ReadinessGuard(
                board -> List.of(new RepositoryUrls.Found(REPOSITORY, "petstore-factory")));
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));

        assertThat(guard.check(verdict, board("""
                Create a web API that retrieves a joke from https://api.chucknorris.io/jokes/random.
                AC-1: The name is not empty.
                """))).isEqualTo(new Checked<>(verdict, List.of()));
        assertThatThrownBy(() -> new ReadinessGuard(null)).isInstanceOf(NullPointerException.class)
                .hasMessage("projects");
    }

    @Test
    void aMappedProjectTakesTheJudgesRepositoryQuestionOutAndLeavesItReady() {
        ReadinessGuard guard = new ReadinessGuard(
                board -> List.of(new RepositoryUrls.Found(REPOSITORY, "petstore-factory")));
        Checked<ReadinessVerdict> checked = guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.9,
                List.of("public https repository URL"), List.of("AC-1"), "scripted"), board("AC-1: The name is not empty."));

        assertThat(checked.output().status()).as("the factory holds the URL, so there is nothing to ask")
                .isEqualTo(ReadinessStatus.READY);
        assertThat(checked.output().missing()).isEmpty();
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_KNOWN);
    }

    @Test
    void aMappedProjectLeavesTheOtherQuestionsOfARoundStanding() {
        ReadinessGuard guard = new ReadinessGuard(
                board -> List.of(new RepositoryUrls.Found(REPOSITORY, "petstore-factory")));
        Checked<ReadinessVerdict> checked = guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4,
                List.of("the repository link", "  ", "retention period"), List.of(), "scripted"),
                board("AC-1: The name is not empty."));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly("retention period");
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_KNOWN);
    }

    @Test
    void aRepositoryOnTheBoardTakesTheJudgesRepositoryQuestionOut() {
        Checked<ReadinessVerdict> checked = this.guard.check(
                ready(List.of(ReadinessGuard.REPOSITORY_MISSING), List.of("AC-1")),
                board("AC-1: Refunds are audited. " + REPOSITORY));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.READY);
        assertThat(checked.output().missing()).isEmpty();
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_KNOWN);
    }

    @Test
    void aMappedProjectCarriesAReadyVerdictOnABoardWithoutRequirements() {
        ReadinessGuard guard = new ReadinessGuard(
                board -> List.of(new RepositoryUrls.Found(REPOSITORY, "petstore-factory")));
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));

        assertThat(guard.check(verdict, new BoardView(this.memory, this.codec, WORK)))
                .as("there are no criteria to read for a conflict").isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void aQuestionAboutARepositoryThatIsNotItsUrlStands() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4,
                List.of("which repository branch to read"), List.of(), "scripted");

        assertThat(this.guard.check(verdict, board("AC-1: Refunds are audited. " + REPOSITORY)))
                .as("only a question for a URL is one the factory can answer itself")
                .isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void anApiUrlInTheStoryDoesNotSatisfyTheRepositoryQuestion() {
        Checked<ReadinessVerdict> checked = this.guard.check(ready(List.of(), List.of("AC-1")), board("""
                Create a web API that retrieves a joke from https://api.chucknorris.io/jokes/random.
                AC-1: The name is not empty.
                """));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly(ReadinessGuard.REPOSITORY_MISSING);
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_REQUIRED);
    }

    @Test
    void aRepositoryNamedInAnAnswerIsEnough() {
        BoardView board = board("AC-1: Refunds are audited.");
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(this.codec.entry(MemoryId.PRIOR_QA, "Use " + REPOSITORY)));
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));

        assertThat(this.guard.check(verdict, board)).isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void aVerdictWithoutAStatusOnABoardIsLeftForThePolicy() {
        ReadinessVerdict verdict = new ReadinessVerdict(null, 0.4, List.of(), List.of(), "no status");

        assertThat(this.guard.check(verdict, board("AC-1: Refunds are audited.")))
                .isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void readyOnContradictoryCriteriaIsDowngradedWithTheQuestion() {
        Checked<ReadinessVerdict> checked = this.guard.check(ready(List.of(), List.of("AC-1")), board(CONTRADICTORY));

        assertThat(checked.output()).isEqualTo(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.9,
                List.of("which of AC-1 and AC-2 holds"), List.of("AC-1"), "scripted"));
        assertThat(checked.corrections()).containsExactly(ReasonCode.CONTRADICTORY_CRITERIA);
        assertThat(this.guard.verify(ready(List.of(), List.of("AC-1")), board(CONTRADICTORY)).status())
                .as("verify with the board applies every rule").isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
    }

    @Test
    void readyOnCriteriaThatHoldTogetherIsKept() {
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));

        assertThat(this.guard.check(verdict, board("AC-1: Refunds are audited.\nAC-2: Refunds are fast.\n" + REPOSITORY)))
                .isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void onlyTheNewestRequirementsAreRead() {
        BoardView board = board(CONTRADICTORY);
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS,
                        "AC-1: A card payment can be refunded within 30 days. " + REPOSITORY)));
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));

        assertThat(this.guard.check(verdict, board).corrections()).isEmpty();
    }

    @Test
    void designQuestionsAreDroppedAndAStatedBehaviorBecomesReady() {
        Checked<ReadinessVerdict> checked = this.guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION,
                0.5, List.of(
                        "Endpoint shape (HTTP method, path, input format)",
                        "Validation rules (whitespace, length, trimming)",
                        "Replacement semantics (case sensitivity, regex handling)",
                        "Response JSON field names",
                        "Error status codes (400 vs 50x)",
                        "Timeout/retry handling",
                        "Security measures (rate limiting, sanitization)",
                        "Web server dependency justification"),
                List.of("The name is not empty.", "A failed joke request is told to the person."),
                "design left open"), board("Create a personalized joke. " + REPOSITORY));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.READY);
        assertThat(checked.output().missing()).isEmpty();
        assertThat(checked.output().criteriaChecklist()).containsExactly("The name is not empty.",
                "A failed joke request is told to the person.");
        assertThat(checked.corrections()).containsExactly(ReasonCode.DESIGN_DEFERRED);
    }

    @Test
    void aRequestForADifferentProductStaysAQuestion() {
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.8,
                List.of("A banking request does not belong on a pet store."), List.of("AC-1"), "wrong product");

        assertThat(this.guard.check(verdict, board("Open a savings account. " + REPOSITORY)))
                .isEqualTo(new Checked<>(verdict, List.of()));
    }

    @Test
    void aBusinessQuestionStaysWhenADesignQuestionIsDropped() {
        Checked<ReadinessVerdict> checked = this.guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION,
                0.4, List.of("Error status codes (400 vs 50x)", "retention period"), List.of(), "mixed"),
                board("AC-1: Refunds are audited. " + REPOSITORY));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly("retention period");
        assertThat(checked.corrections()).containsExactly(ReasonCode.DESIGN_DEFERRED);
    }

    @Test
    void aReadyVerdictThatAlsoListedADesignQuestionDropsOnlyThatQuestion() {
        Checked<ReadinessVerdict> checked = this.guard.check(
                ready(List.of("Timeout/retry handling"), List.of("AC-1")),
                board("AC-1: The name is not empty. " + REPOSITORY));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.READY);
        assertThat(checked.output().missing()).isEmpty();
        assertThat(checked.output().criteriaChecklist()).containsExactly("AC-1");
        assertThat(checked.corrections()).containsExactly(ReasonCode.DESIGN_DEFERRED);
    }

    @Test
    void designQuestionsWithNoRequirementsStayUncited() {
        Checked<ReadinessVerdict> checked = this.guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION,
                0.4, List.of("JSON field names"), List.of(), "design"), new BoardView(this.memory, this.codec, WORK));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly(ReadinessGuard.REPOSITORY_MISSING);
        assertThat(checked.output().criteriaChecklist()).isEmpty();
        assertThat(checked.corrections()).containsExactly(ReasonCode.DESIGN_DEFERRED, ReasonCode.REPOSITORY_REQUIRED);
        assertThat(DesignQuestions.asks(null)).isFalse();
        assertThat(DesignQuestions.asks("  ")).isFalse();
        assertThat(DesignQuestions.asks("Is a blank name answered with HTTP 400?")).isTrue();
        assertThat(DesignQuestions.asks("How long is the retention period?")).isFalse();
    }

    @Test
    void designQuestionsAloneCiteTheRequirementsAndBecomeReady() {
        String requirements = "Create a personalized joke from the person's name. " + REPOSITORY;
        Checked<ReadinessVerdict> checked = this.guard.check(new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION,
                0.5, List.of("Web server dependency justification"), List.of(), "only design"), board(requirements));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.READY);
        assertThat(checked.output().missing()).isEmpty();
        assertThat(checked.output().criteriaChecklist()).containsExactly(requirements);
        assertThat(checked.corrections()).containsExactly(ReasonCode.DESIGN_DEFERRED);
    }

    @Test
    void aBoardWithoutRequirementsAsksForARepository() {
        ReadinessVerdict verdict = ready(List.of(), List.of("AC-1"));

        Checked<ReadinessVerdict> checked = this.guard.check(verdict, new BoardView(this.memory, this.codec, WORK));

        assertThat(checked.output().status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(checked.output().missing()).containsExactly(ReadinessGuard.REPOSITORY_MISSING);
        assertThat(checked.corrections()).containsExactly(ReasonCode.REPOSITORY_REQUIRED);
    }

    private BoardView board(String requirements) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, requirements)));
        return new BoardView(this.memory, this.codec, WORK);
    }

    private static ReadinessVerdict ready(List<String> missing, List<String> cited) {
        return new ReadinessVerdict(ReadinessStatus.READY, 0.9, missing, cited, "scripted");
    }
}
