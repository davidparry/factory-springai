package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** A technical design copies the survey, cites the draft, and leaves open only an unsettled choice. */
class TechnicalDesignGuardTest {

    private final ApplicationSurvey survey = new ApplicationSurvey("ledger", "Java", "Maven", "21",
            List.of("com.example:ledger-core"), List.of("com.example.ledger.LedgerApplication"), "");

    private final ComponentDraft draft = ComponentDraft.named("one", "Billing");

    @Test
    void aDesignThatCopiesTheSurveyAndCitesTheDraftFits() {
        assertThat(TechnicalDesignGuard.problem(design("AC-1", List.of()), this.draft, this.survey)).isEmpty();
    }

    @Test
    void aCitationOutsideTheDraftIsRefused() {
        assertThat(TechnicalDesignGuard.problem(design("AC-9", List.of()), this.draft, this.survey))
                .contains("c1 cites AC-9, which no component cites; cite one of AC-1");
    }

    @Test
    void anOptionTheSurveyAlreadySettledIsRefusedAndOneItDoesNotMentionStands() {
        TechnicalDesign settled = design("AC-1", List.of(new TechnicalDesign.OpenDecision("Which build?",
                List.of("Maven", "Gradle"))));
        TechnicalDesign open = design("AC-1", List.of(new TechnicalDesign.OpenDecision(
                "Which database stores the records?", List.of("Postgres", "MongoDB"))));

        assertThat(TechnicalDesignGuard.problem(settled, this.draft, this.survey))
                .contains("Which build? leaves open Maven, which the survey already settled");
        assertThat(TechnicalDesignGuard.problem(open, this.draft, this.survey)).isEmpty();
    }

    @Test
    void aChangeWithoutAScenarioIsRefused() {
        TechnicalDesign design = new TechnicalDesign(this.survey.name(), this.survey.language(), this.survey.build(),
                this.survey.present(), List.of(new TechnicalDesign.Change("c1", "AC-1", "record the charge", false)),
                List.of(), List.of());

        assertThat(TechnicalDesignGuard.problem(design, this.draft, this.survey))
                .contains("c1 has no given, when and then citing AC-1");
    }

    @Test
    void aScenarioThatCitesAnUnknownIdOrOmitsAClauseIsRefused() {
        TechnicalDesign unknown = design("AC-1", List.of(),
                new TechnicalDesign.Scenario("s1", "AC-9", "a charge exists", "it is recorded", "it is stored"));
        TechnicalDesign blank = design("AC-1", List.of(),
                new TechnicalDesign.Scenario("s1", "AC-1", "a charge exists", "it is recorded", " "));

        assertThat(TechnicalDesignGuard.problem(unknown, this.draft, this.survey))
                .contains("s1 cites AC-9, which no component cites; cite one of AC-1");
        assertThat(TechnicalDesignGuard.problem(blank, this.draft, this.survey))
                .contains("s1 needs a given, a when and a then");
    }

    @Test
    void aMissingSurveyOrDraftIsItsOwnProblem() {
        TechnicalDesign design = design("AC-1", List.of());

        assertThat(TechnicalDesignGuard.problem(design, this.draft, null)).contains("the application survey is missing");
        assertThat(TechnicalDesignGuard.problem(design, null, this.survey)).contains("the component draft is missing");
    }

    private TechnicalDesign design(String requirement, List<TechnicalDesign.OpenDecision> decisions) {
        return design(requirement, decisions, new TechnicalDesign.Scenario("s1", requirement,
                "the application records a charge", "a charge is recorded",
                "the charge uses the currency the build already uses"));
    }

    private TechnicalDesign design(String requirement, List<TechnicalDesign.OpenDecision> decisions,
            TechnicalDesign.Scenario scenario) {
        return new TechnicalDesign(this.survey.name(), this.survey.language(), this.survey.build(),
                this.survey.present(), List.of(new TechnicalDesign.Change("c1", requirement, "record the charge", false)),
                decisions, List.of(scenario));
    }
}
