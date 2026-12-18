package com.davidparry.factory.domain.testing;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.design.TechnicalDesign;

import static org.assertj.core.api.Assertions.assertThat;

class TestingOutputsTest {

    @Test
    void aSetupChoiceTrimsItsNamesAndABlankGlueTakesTheDefault() {
        TestSetupPlan.Choice choice = new TestSetupPlan.Choice(" shop ", " . ", " maven-cucumber ", true, " ", "why");

        assertThat(choice).isEqualTo(new TestSetupPlan.Choice("shop", ".", "maven-cucumber", true, null, "why"));
        assertThat(new TestSetupPlan.Choice(null, null, null, null, null, null))
            .isEqualTo(new TestSetupPlan.Choice("", "", "", null, null, ""));
        assertThat(new TestSetupPlan.Choice("", "", "", null, " com.shop.steps ", "").glue()).isEqualTo("com.shop.steps");
        assertThat(new TestSetupPlan(null)).isEqualTo(TestSetupPlan.none());
    }

    @Test
    void aDraftListsEveryScenarioWithItsFeature() {
        ScenarioDraft.Scenario add = new ScenarioDraft.Scenario(" REQ-1 ", 1, " Add ", Arrays.asList(" Given a cart ", null));
        ScenarioDraft.Feature cart = new ScenarioDraft.Feature(" shop ", " . ", " f/cart.feature ", " Cart ", List.of(add));
        ScenarioDraft draft = new ScenarioDraft(List.of(cart));

        assertThat(add).isEqualTo(new ScenarioDraft.Scenario("REQ-1", 1, "Add", List.of("Given a cart", "")));
        assertThat(cart.path()).isEqualTo("f/cart.feature");
        assertThat(draft.scenarios()).containsExactly(new ScenarioDraft.Placed(cart, add));
        assertThat(new ScenarioDraft(null).features()).isEmpty();
        assertThat(new ScenarioDraft.Feature(null, null, null, null, null))
            .isEqualTo(new ScenarioDraft.Feature("", "", "", "", List.of()));
        assertThat(new ScenarioDraft.Scenario(null, 0, null, null)).isEqualTo(new ScenarioDraft.Scenario("", 0, "", List.of()));
    }

    @Test
    void redTestsKeepTheFactorysRunAndAFileTellsWhichIdsItTags() {
        RedTests.TestFile file = new RedTests.TestFile(" shop ", " . ", " src/test/java/CartTest.java ",
                "@Tag(\"REQ-1\") class CartTest {}", Arrays.asList(" REQ-1 ", "REQ-2", null));
        TestRun run = TestRun.unverified("shop", ".", TestRun.RED, List.of("no JDK"));
        RedTests tests = new RedTests(List.of(file), null, null);

        assertThat(file.requirementIds()).containsExactly("REQ-1", "REQ-2", "");
        assertThat(file.tagged()).containsExactly("REQ-1");
        assertThat(tests.withRun(run).run()).isEqualTo(run);
        assertThat(tests.withRun(run).withRun(null)).isEqualTo(tests);
        assertThat(new RedTests(null, List.of(), null).files()).isEmpty();
        assertThat(new RedTests.TestFile(null, null, null, null, null))
            .isEqualTo(new RedTests.TestFile("", "", "", "", List.of()));
    }

    @Test
    void aStubIsAClassUnlessItSaysOtherwiseAndAMethodReturnsVoidUnlessItSaysOtherwise() {
        RedTests.Parameter cents = new RedTests.Parameter(" long ", " cents ");
        RedTests.Method pay = new RedTests.Method(" pay ", " ", List.of(cents), false);
        RedTests.Stub stub = new RedTests.Stub(" shop ", " . ", " com.shop.Checkout ", " ", List.of("java.util.List"),
                List.of(new RedTests.Constructor(List.of(cents))), List.of(pay));

        assertThat(stub.kind()).isEqualTo("class");
        assertThat(stub.type()).isEqualTo("com.shop.Checkout");
        assertThat(pay).isEqualTo(new RedTests.Method("pay", "void", List.of(new RedTests.Parameter("long", "cents")), false));
        assertThat(new RedTests.Method("total", " long ", null, true).returns()).isEqualTo("long");
        assertThat(new RedTests.Stub(null, null, null, " interface ", null, null, null))
            .isEqualTo(new RedTests.Stub("", "", "", "interface", List.of(), List.of(), List.of()));
        assertThat(new RedTests.Stub("", "", "", null, null, null, null).kind()).isEqualTo("class");
        assertThat(new RedTests.Method(null, null, null, false))
            .isEqualTo(new RedTests.Method("", "void", List.of(), false));
        assertThat(new RedTests.Constructor(null).parameters()).isEmpty();
        assertThat(new RedTests.Parameter(null, null)).isEqualTo(new RedTests.Parameter("", ""));
        assertThat(new SpecRequirement(null, null, null, null)).isEqualTo(new SpecRequirement("", "", "", List.of()));
    }

    @Test
    void theBriefShowsTheRequirementsTheDesignTheFactsTheScenariosAndTheNotes() {
        TechnicalDesign design = new TechnicalDesign(null, List.of(new TechnicalDesign.Change("REQ-1", "add pay")),
                null, null, " Pay with a card. ");
        ScenarioDraft draft = new ScenarioDraft(List.of(new ScenarioDraft.Feature("shop", ".",
                "src/test/resources/features/pay.feature", "Pay", List.of(new ScenarioDraft.Scenario("REQ-1", 2,
                        "Pay in full", List.of("Given a cart", "When I pay", "Then it is paid"))))));
        TestingBrief brief = new TestingBrief(" As a shopper I pay. ", null, design, null, draft, null)
            .with(List.of(TestingFixtures.requirement("REQ-1", "Given a cart, when I pay, then it is paid", "Given x")),
                    TestingFixtures.shop(), List.of("No step defines \"When I pay\"."));

        assertThat(brief.render()).isEqualTo("""
                Requirements:
                As a shopper I pay.

                Requirements this run wrote:
                - REQ-1 in shop: Title of REQ-1
                  1. Given a cart, when I pay, then it is paid
                  2. Given x

                Technical design:
                Pay with a card.
                - REQ-1: add pay

                %s
                Scenarios written:
                src/test/resources/features/pay.feature in unit .: Feature: Pay
                  @REQ-1 Scenario: Pay in full (criterion 2)
                    Given a cart
                    When I pay
                    Then it is paid

                Notes:
                - No step defines "When I pay".
                """.formatted(TestingFixtures.shop().text()));
    }

    @Test
    void aBareBriefLeavesOutWhatItLacks() {
        TestingBrief brief = new TestingBrief(null, null, null, null, null, null);

        assertThat(brief.render()).isEqualTo("""
                Requirements:


                Project facts: no checkout was inspected.
                """);
    }

    @Test
    void theSetupStepsBriefHoldsTheRequirementsAndTheFactsAlone() {
        TestingBrief brief = new TestingBrief(" As a shopper I pay. ", null, null, null, null, null)
            .with(List.of(), TestingFixtures.shop(), List.of());

        assertThat(brief.render()).isEqualTo("""
                Requirements:
                As a shopper I pay.

                %s""".formatted(TestingFixtures.shop().text()));
    }
}
