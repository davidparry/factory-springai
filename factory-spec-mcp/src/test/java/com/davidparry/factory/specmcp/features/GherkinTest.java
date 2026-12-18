package com.davidparry.factory.specmcp.features;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.specmcp.catalog.SpecException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GherkinTest {

    @Test
    void aFeatureReadsWithItsHeaderNarrativeScenariosAndClosingComments() {
        FeatureDoc doc = Gherkin.parse("features/pay.feature", """
                # Payments
                #
                # owner: checkout
                @payments
                Feature: Pay
                  Shoppers pay for their order.

                  Cards and vouchers.

                  @REQ-001 @payments
                  Scenario: By card
                    Given a cart
                    When I pay by card
                    Then the order is paid

                  # More to come

                  # owner: payments
                """);
        assertThat(doc.tree()).containsExactly(
                java.util.Map.entry("path", "features/pay.feature"),
                java.util.Map.entry("name", "Pay"),
                java.util.Map.entry("tags", java.util.List.of("@payments")),
                java.util.Map.entry("comments", java.util.List.of("# Payments", "#", "# owner: checkout")),
                java.util.Map.entry("description", java.util.List.of("Shoppers pay for their order.", "Cards and vouchers.")),
                java.util.Map.entry("scenarios", java.util.List.of(java.util.Map.of("name", "By card",
                        "tags", java.util.List.of("@REQ-001", "@payments"),
                        "steps", java.util.List.of("Given a cart", "When I pay by card", "Then the order is paid")))),
                java.util.Map.entry("trailing", java.util.List.of("  # More to come", "", "  # owner: payments")));
        assertThat(doc.allTags()).containsExactly("@payments", "@REQ-001");
        assertThat(doc.summary()).isEqualTo(new FeatureSummary("features/pay.feature", "Pay", 1));
    }

    @Test
    void aFeatureWithoutCommentsOrNarrativeLeavesThemOut() {
        FeatureDoc doc = Gherkin.parse("pay.feature", "Feature: Pay\n  Scenario: By card\n    Given a cart\n");
        assertThat(doc.tree()).containsOnlyKeys("path", "name", "tags", "scenarios");
        FeatureDoc headerOnly = Gherkin.parse("pay.feature", "# header\nFeature: Pay\n");
        assertThat(headerOnly.comments()).containsExactly("# header");
        assertThat(headerOnly.trailing()).isEmpty();
    }

    @Test
    void textThatIsNotAFeatureIsRefused() {
        assertThatThrownBy(() -> Gherkin.parse("bad.feature", "@REQ-001\nnot a feature\n"))
            .isInstanceOf(SpecException.class)
            .hasMessageStartingWith("bad.feature: not valid Gherkin - ");
        assertThatThrownBy(() -> Gherkin.parse("empty.feature", "# nothing here\n"))
            .isInstanceOf(SpecException.class)
            .hasMessage("empty.feature: not valid Gherkin - the file has no Feature");
    }

    @Test
    void theStepsCucumberRunsIncludeTheBackgroundAndEveryOutlineRow() {
        assertThat(Gherkin.pickleSteps("cart.feature", """
                Feature: Cart
                  Background:
                    Given a cart
                  Scenario Outline: Pay by <method>
                    When I pay by <method>
                    Examples:
                      | method  |
                      | card    |
                      | voucher |
                """)).containsExactly(new Gherkin.PickleStep("Pay by card", "a cart"),
                        new Gherkin.PickleStep("Pay by card", "I pay by card"),
                        new Gherkin.PickleStep("Pay by voucher", "a cart"),
                        new Gherkin.PickleStep("Pay by voucher", "I pay by voucher"));
        assertThat(Gherkin.pickleSteps("empty.feature", "Feature: Empty\n")).isEmpty();
        assertThatThrownBy(() -> Gherkin.pickleSteps("bad.feature", "not a feature\n"))
            .isInstanceOf(SpecException.class)
            .hasMessageStartingWith("bad.feature: not valid Gherkin - ");
    }
}
