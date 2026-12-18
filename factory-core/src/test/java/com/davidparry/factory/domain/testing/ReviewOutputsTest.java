package com.davidparry.factory.domain.testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.design.TechnicalDesign;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewOutputsTest {

    private static final ArchitectureReview.Finding SCENARIO = new ArchitectureReview.Finding(" scenario ",
            " pay.feature#Pay ", " REQ-1 ", " misstated-rule ", " It pays twice. ", " Pay once. ", null);

    private static final ArchitectureReview.Finding STUB = new ArchitectureReview.Finding("stub", "com.shop.Checkout",
            "REQ-1", "belongs-on-existing-type", "Cart already totals.", "Add pay to Cart.", " com.shop.Cart ");

    @Test
    void aReviewTrimsWhatItSaysAndTellsWhetherItSendsTheScenariosBack() {
        ArchitectureReview review = new ArchitectureReview(" revise ", List.of(SCENARIO, STUB), false);

        assertThat(SCENARIO).isEqualTo(new ArchitectureReview.Finding("scenario", "pay.feature#Pay", "REQ-1",
                "misstated-rule", "It pays twice.", "Pay once.", ""));
        assertThat(review.verdict()).isEqualTo(ArchitectureReview.REVISE);
        assertThat(review.approved()).isFalse();
        assertThat(review.scenarios()).isTrue();
        assertThat(new ArchitectureReview("revise", List.of(STUB), false).scenarios()).isFalse();
        assertThat(review.marked(true)).isEqualTo(new ArchitectureReview("revise", List.of(SCENARIO, STUB), true));
        assertThat(review.marked(true).marked(false)).isEqualTo(review);
        assertThat(new ArchitectureReview(ArchitectureReview.APPROVED, null, false).approved()).isTrue();
        assertThat(new ArchitectureReview(null, null, null)).isEqualTo(new ArchitectureReview("", List.of(), false));
        assertThat(new ArchitectureReview.Finding(null, null, null, null, null, null, null))
            .isEqualTo(new ArchitectureReview.Finding("", "", "", "", "", "", ""));
    }

    @Test
    void aFindingIsTheNoteTheStepThatWritesItsTargetAgainIsGiven() {
        assertThat(SCENARIO.note())
            .isEqualTo("misstated-rule in the scenario pay.feature#Pay (REQ-1): It pays twice. Change: Pay once.");
        assertThat(STUB.note()).isEqualTo("belongs-on-existing-type in the stub com.shop.Checkout (REQ-1): Cart already"
                + " totals. Change: Add pay to Cart. Its home: com.shop.Cart.");
    }

    @Test
    void theReviewBriefShowsWhatTheTestingStepsWroteAndTheCodeItTouches() {
        TechnicalDesign design = new TechnicalDesign(null, List.of(new TechnicalDesign.Change("REQ-1", "add pay")),
                null, null, " Pay with a card. ");
        ScenarioDraft draft = new ScenarioDraft(List.of(new ScenarioDraft.Feature("shop", ".",
                "src/test/resources/features/pay.feature", "Pay", List.of(new ScenarioDraft.Scenario("REQ-1", 1,
                        "Pay in full", List.of("Given a cart", "When I pay", "Then it is paid"))))));
        RedTests tests = new RedTests(List.of(
                new RedTests.TestFile("shop", ".", "src/test/java/com/shop/CheckoutTest.java",
                        "\n@Tag(\"REQ-1\") class CheckoutTest {}\n", List.of("REQ-1")),
                new RedTests.TestFile("shop", ".", "src/test/java/com/shop/PaySteps.java", "class PaySteps {}", null)),
                List.of(new RedTests.Stub("shop", ".", "com.shop.Checkout", "class", List.of(), List.of(
                        new RedTests.Constructor(List.of(new RedTests.Parameter("com.shop.Cart", "cart")))), List.of(
                        new RedTests.Method("pay", "void", List.of(new RedTests.Parameter("long", "amount"),
                                new RedTests.Parameter("String", "currency")), true)))),
                List.of(new RedTests.Members("shop", ".", "com.shop.Cart", List.of(), List.of(
                        new RedTests.Method("total", "long", List.of(), false)))), null);
        ReviewBrief brief = new ReviewBrief(" As a shopper I pay. ", null, design, null, draft, tests, null, null)
            .with(List.of(TestingFixtures.requirement("REQ-1", "pay in full")), TestingFixtures.shop(),
                    "\ncom.shop.Cart (class): add(Item), items()\n", List.of(SCENARIO.note()));

        assertThat(brief.render()).isEqualTo("""
                Requirements:
                As a shopper I pay.

                Requirements this run wrote:
                - REQ-1 in shop: Title of REQ-1
                  1. pay in full

                Technical design:
                Pay with a card.
                - REQ-1: add pay

                %s
                Scenarios written:
                src/test/resources/features/pay.feature in unit .: Feature: Pay
                  @REQ-1 Scenario: Pay in full (criterion 1)
                    Given a cart
                    When I pay
                    Then it is paid

                Tests written:
                --- src/test/java/com/shop/CheckoutTest.java in unit ., for REQ-1
                @Tag("REQ-1") class CheckoutTest {}
                --- src/test/java/com/shop/PaySteps.java in unit .
                class PaySteps {}

                Stubs written, every member throwing until the code is written:
                - class com.shop.Checkout in unit .
                    Checkout(com.shop.Cart cart)
                    static void pay(long amount, String currency)

                Methods added to types that exist, each throwing until the code is written:
                - com.shop.Cart in unit .
                    long total()

                The code they touch, as the spec server outlines it:
                com.shop.Cart (class): add(Item), items()

                Notes:
                - misstated-rule in the scenario pay.feature#Pay (REQ-1): It pays twice. Change: Pay once.
                """.formatted(TestingFixtures.shop().text()));
    }

    @Test
    void aBareReviewBriefLeavesOutWhatItLacks() {
        ReviewBrief brief = new ReviewBrief(null, null, null, null, null, null, " ", null);

        assertThat(brief.render()).isEqualTo("""
                Requirements:


                Project facts: no checkout was inspected.
                """);
    }
}
