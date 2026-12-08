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
