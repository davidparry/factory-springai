package com.davidparry.factory.domain.design;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** A technical design document is written only for a change the survey does not already contain. */
class TechnicalDesignDocumentTest {

    private final ApplicationSurvey survey = new ApplicationSurvey("ledger", "Java", "Maven", "21",
            List.of("com.example:ledger-core"), List.of("com.example.ledger.LedgerApplication"), "");

    @Test
    void anUpdateOfBehaviorTheSurveyContainsHasNoDocument() {
        assertThat(TechnicalDesignDocument.of(design(false))).isEmpty();
    }

    @Test
    void anAdditionIsADocumentHeadedByTheRequirementAndItsScenario() {
        TechnicalDesignDocument document = TechnicalDesignDocument.of(design(true)).orElseThrow();

        assertThat(document.requirementIds()).containsExactly("AC-1");
        assertThat(document.text()).contains("## AC-1", "c1 adds: record the charge.", "Given a charge exists",
                "When it is recorded", "Then it is stored");
    }

    private TechnicalDesign design(boolean addition) {
        return new TechnicalDesign(this.survey.name(), this.survey.language(), this.survey.build(),
                this.survey.present(),
                List.of(new TechnicalDesign.Change("c1", "AC-1", "record the charge", addition)), List.of(),
                List.of(new TechnicalDesign.Scenario("s1", "AC-1", "a charge exists", "it is recorded",
                        "it is stored")));
    }
}
