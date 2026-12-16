package com.davidparry.factory.specmcp.rules;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.catalog.Requirement;

import static com.davidparry.factory.specmcp.rules.Requirements.actionable;
import static org.assertj.core.api.Assertions.assertThat;

class RefinerTest {

    private static Requirement worded(String story, String... criteria) {
        Requirement requirement = actionable("REQ-001");
        requirement.story = story;
        requirement.acceptanceCriteria = new ArrayList<>(List.of(criteria));
        return requirement;
    }

    @Test
    void aStoryNeedsItsActorAndItsWhyInPlainWords() {
        assertThat(Refiner.review(worded("I want to pay quickly and easily"))).containsExactly(
                "story: missing the actor - start with 'As a ...' so we know who this is for",
                "story: missing the why - finish with 'so that ...' so the value is explicit",
                "story: 'quickly' is ambiguous - describe the observable behavior instead",
                "story: 'easily' is ambiguous - describe the observable behavior instead");
    }

    @Test
    void aCriterionHasOneWhenAConcreteOutcomeAndNoVagueWords() {
        String twoActions = "Given a cart, when I pay and when I refund, then the total is 0";
        String vague = "Given a cart, when I pay, then it works properly";
        assertThat(Refiner.review(worded(Requirements.STORY, twoActions, vague, "Given a blank card, when I pay"))).containsExactly(
                "criterion \"" + twoActions + "\": covers more than one action - split it so each criterion has a single When",
                "criterion \"" + vague + "\": the outcome is not concrete - state the exact expected value after 'then'",
                "criterion \"" + vague + "\": 'properly' is ambiguous - state exactly what happens");
    }

    @Test
    void criteriaNeedAnEdgeCaseBesideTheHappyPath() {
        assertThat(Refiner.review(worded(Requirements.STORY, "Given a cart, when I pay, then the total is 5")))
            .containsExactly("criteria: only happy paths - add at least one edge case (empty, invalid, or error input)");
        assertThat(Refiner.review(worded(Requirements.STORY, "Given the name \"\", when I pay, then the total is 5"))).isEmpty();
        assertThat(Refiner.review(worded(Requirements.STORY))).isEmpty();
    }
}
