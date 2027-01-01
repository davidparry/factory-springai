package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TechnicalDesignGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final TechnicalDesignGuard guard = new TechnicalDesignGuard(this.codec);

    @Test
    void aDesignThatCitesTheDraftAndLeavesAnUnsettledChoicePasses() {
        drafted();
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent("design.technical"),
                List.of(new com.davidparry.factory.domain.memory.NewEntry(MemoryId.SURVEY, "String", "note")));
        surveyed(bootSurvey());
        TechnicalDesign design = design(List.of(new TechnicalDesign.Change("AC-1", "record the charge")),
                List.of(new TechnicalDesign.Decision("Which database stores the charge?", "postgres", "h2")));

        assertThat(this.guard.verify(design, board())).isEqualTo(design);
    }

    @Test
    void aNarrativeWithValidExistingCitationsNeedsNoNewObligation() {
        drafted();
        TechnicalDesign design = new TechnicalDesign(null,
                List.of(new TechnicalDesign.Change("AC-1", "keep the recorded outcome")), List.of(), List.of(),
                "Use the existing charge requirement for the recorded outcome.");

        assertThat(this.guard.verify(design, board())).isSameAs(design);
    }

    @Test
    void normalizedCriteriaInTheProposalMustBeDistinctEvenWithDifferentTitlesAndStories() {
        TechnicalDesign.Requirement first = obligation("Accept", "As a shopper, I want an answer.",
                "the request is accepted and recorded");
        TechnicalDesign.Requirement duplicate = new TechnicalDesign.Requirement("Record", "As a store, keep the answer.",
                "GIVEN the pet's available", "WHEN  adoption is requested!", "Then the REQUEST is accepted and recorded.");
        TechnicalDesign.Requirement distinct = obligation("Refuse", first.story(), "the request is refused and recorded");

        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(first, duplicate), "Design.")))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                        "the technical proposal repeats a criterion; state each obligation once"));
        assertThat(this.guard.verify(new TechnicalDesign(List.of(first, distinct), "Design.")).requirements())
                .containsExactly(first, distinct);
    }

    @Test
    void punctuationThatChangesTheConditionDoesNotCollapseDifferentObligations() {
        TechnicalDesign.Requirement debit = new TechnicalDesign.Requirement("Debit", "As an accountant, I want a log.",
                "the amount is <0", "the charge is posted", "it is logged");
        TechnicalDesign.Requirement credit = new TechnicalDesign.Requirement("Credit", debit.story(),
                "the amount is >0", debit.when(), debit.then());

        assertThat(this.guard.verify(new TechnicalDesign(List.of(debit, credit), "Banking design.")).requirements())
                .containsExactly(debit, credit);
    }

    @Test
    void aCitationOutsideTheDraftFailsTheTry() {
        drafted();
        TechnicalDesign design = new TechnicalDesign(null, List.of(new TechnicalDesign.Change("REQ-9", "work")),
                List.of(), List.of(), "A design that reuses a requirement.");

        assertThatThrownBy(() -> this.guard.verify(design, board())).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                        "REQ-9 is not cited by the draft; cite one of AC-1"));
    }

    @Test
    void anEmptyChangeListFails() {
        drafted();

        assertThatThrownBy(() -> this.guard.verify(design(List.of(), List.of()), board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                        "the technical design needs a change that cites the draft"));
    }

    @Test
    void aChoiceTheSurveyAlreadySettledIsRefused() {
        drafted();
        surveyed(bootSurvey());

        assertThatThrownBy(() -> this.guard.verify(design(List.of(new TechnicalDesign.Change("AC-1", "serve")),
                List.of(new TechnicalDesign.Decision("Which web server?", "tomcat", "jetty"))), board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                        "the survey already settles \"Which web server?\""));
    }

    @Test
    void aBlankRequirementAndAMissingDraftFail() {
        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(), ""))).isInstanceOf(
                StepFailureException.class);
        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(new TechnicalDesign.Requirement("", "",
                "", "", "")), "A design."))).isInstanceOf(StepFailureException.class);
        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Title",
                "", "g", "w", "t")), "A design."))).isInstanceOf(StepFailureException.class);
        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Title",
                "Story", "", "w", "t")), "A design."))).isInstanceOf(StepFailureException.class);
        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Title",
                "Story", "g", "", "t")), "A design."))).isInstanceOf(StepFailureException.class);
        assertThatThrownBy(() -> this.guard.verify(new TechnicalDesign(List.of(new TechnicalDesign.Requirement("Title",
                "Story", "g", "w", "")), "A design."))).isInstanceOf(StepFailureException.class);
        assertThatThrownBy(() -> this.guard.verify(design(List.of(new TechnicalDesign.Change("AC-1", "work")),
                List.of()), board())).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "the component draft is missing"));
        drafted();
        assertThat(this.guard.verify(design(List.of(new TechnicalDesign.Change("AC-1", "work")), List.of()), board()))
                .isNotNull();
    }

    @Test
    void aLanguageTheSurveyNamesIsNotLeftOpen() {
        ApplicationSurvey survey = new ApplicationSurvey("ledger-widget", "java", "maven", "21",
                List.of("org.example:ledger"), List.of(), true);

        assertThat(survey.settles("Which language?", "kotlin", "scala")).isTrue();
        assertThat(survey.settles("Which maven?", "bazel", "ant")).isTrue();
        assertThat(survey.settles("Which gradle?", "bazel", "ant")).isTrue();
        ApplicationSurvey boot = bootSurvey();
        assertThat(boot.settles("Which http server?", "aa", "bb")).isTrue();
        assertThat(boot.settles("Which servlet?", "aa", "bb")).isTrue();
        assertThat(survey.settles("Which database stores the charge?", "java", "h2")).isTrue();
        assertThat(survey.settles("Which database stores the charge?", "zz", "java")).isTrue();
        assertThat(survey.settles("Which database stores the charge?", "postgres", "h2")).isFalse();
        assertThat(survey.settles(null, "x", "y")).isFalse();
        ApplicationSurvey blank = new ApplicationSurvey("n", "", "", "", List.of(), List.of(), true);
        assertThat(blank.settles("Which language?", "kotlin", "scala")).isFalse();
        assertThat(blank.settles("Which build?", "bazel", "ant")).isFalse();
        assertThat(blank.settles("Which web server?", "tomcat", "jetty")).isFalse();
        assertThat(new TechnicalDesign.Change(null, null).requirementId()).isEmpty();
        assertThat(new TechnicalDesign.Decision(null, null, null).question()).isEmpty();
        assertThat(new TechnicalDesign.Application(null, null, null, null).name()).isEmpty();
        assertThat(new ApplicationRead(null, null).waiting()).isEmpty();
        assertThat(new ApplicationRead(new ApplicationSurvey("n", "", "", "", List.of(), List.of(), false), "")
                .ready()).isFalse();
        assertThat(new TechnicalDesign(null, null, null, null, null).design()).isEmpty();
        assertThat(new TechnicalDesign.Requirement(null, null, null, null, null).title()).isEmpty();
        assertThat(new com.davidparry.factory.domain.run.ApplicationLocator(null).missing()).isTrue();
        assertThat(com.davidparry.factory.domain.run.ApplicationLocator.none().restricted()).isFalse();
        assertThat(com.davidparry.factory.domain.run.ApplicationLocator.parse("https://github.com/acme/widget.git")
                .restricted()).isFalse();
        assertThat(new ApplicationSurvey(null, null, null, null, null, null, false).text()).contains("Name:");
    }

    private static ApplicationSurvey bootSurvey() {
        return new ApplicationSurvey("ledger-widget", "java", "maven", "21",
                List.of("org.springframework.boot:spring-boot-starter", "spring-boot"), List.of("LedgerApplication.java"),
                true);
    }

    private static TechnicalDesign.Requirement obligation(String title, String story, String outcome) {
        return new TechnicalDesign.Requirement(title, story, "the pet's available", "adoption is requested", outcome);
    }

    private static TechnicalDesign design(List<TechnicalDesign.Change> changes, List<TechnicalDesign.Decision> open) {
        return new TechnicalDesign(new TechnicalDesign.Application("ledger-widget", "java", "maven", "a library"),
                changes, open, List.of(new TechnicalDesign.Requirement("Charge",
                        "As a service, I want the charge recorded, so that the ledger matches.", "a charge is accepted",
                        "it is stored", "the charge is recorded")), "Record the charge with the build already there.");
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    private void drafted() {
        ComponentDraft draft = ComponentDraft.named("one", "ledger");
        StepAttempt record = StepAttempt.succeeded(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, this.codec.typeOf(ComponentDraft.class), this.codec.encode(draft));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(AgentId.DESIGN_COMPONENTS.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, record)));
    }

    private void surveyed(ApplicationSurvey survey) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent("design.technical"),
                List.of(this.codec.entry(MemoryId.SURVEY, survey)));
    }
}
