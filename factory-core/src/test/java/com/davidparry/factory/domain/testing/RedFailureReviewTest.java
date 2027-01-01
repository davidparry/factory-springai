package com.davidparry.factory.domain.testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RedFailureReviewTest {

    @Test
    void evidenceIncludesWrappedCausesAndOnlyCitedRequirementsFromTheTestedRepository() {
        TestRun baseline = new TestRun("shop", ".", TestRun.BASELINE, TestRun.PASSED, true, 0,
                1, 0, 0, 0, List.of(), "");
        TestRun.Outcome wrapped = new TestRun.Outcome("Shipping > applies free shipping", "errored",
                "io.cucumber.core.exception.CucumberException", "Could not invoke step",
                "java.lang.UnsupportedOperationException: not implemented: ShippingPolicy.fee");
        TestRun red = new TestRun("shop", ".", TestRun.RED, TestRun.FAILED, true, 1,
                2, 0, 1, 0, List.of(wrapped), "");
        RedFailureReview evidence = new RedFailureReview(List.of(
                new SpecRequirement("shop", "REQ-1", "Free shipping", List.of("At $50, shipping is free.")),
                new SpecRequirement("shop", "REQ-2", "Uncited checkout requirement", List.of("A receipt is sent.")),
                new SpecRequirement("billing", "REQ-1", "Requirement in another checkout", List.of("Bills use EUR."))),
                baseline, red, List.of(RedCheck.Expected.scenario("applies free shipping", "REQ-1")), List.of());

        assertThat(evidence.render()).contains("drafted requirement IDs: [REQ-1]",
                "cause: java.lang.UnsupportedOperationException: not implemented: ShippingPolicy.fee",
                "REQ-1: Free shipping")
            .doesNotContain("Uncited checkout requirement", "Requirement in another checkout");
    }

    @Test
    void aPassingOutcomeIsLeftOutOfTheEvidence() {
        TestRun baseline = new TestRun("shop", ".", TestRun.BASELINE, TestRun.PASSED, true, 0, 1, 0, 0, 0, List.of(),
                "");
        TestRun.Outcome passed = new TestRun.Outcome("Shipping > already works", "passed", "", "", "");
        TestRun.Outcome failed = new TestRun.Outcome("Shipping > applies free shipping", "failed", "AssertionError",
                "missing", "");
        TestRun red = new TestRun("shop", ".", TestRun.RED, TestRun.FAILED, true, 1, 2, 1, 0, 0,
                List.of(passed, failed), "");
        RedFailureReview evidence = new RedFailureReview(List.of(), baseline, red,
                List.of(RedCheck.Expected.scenario("applies free shipping", "REQ-1")), List.of());

        assertThat(evidence.render()).contains("applies free shipping").doesNotContain("already works");
        assertThat(evidence.preExistingFailures()).isEmpty();
    }
}
