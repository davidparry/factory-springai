package com.davidparry.factory.domain.delivery;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.davidparry.factory.domain.testing.TestRun;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryBuildTest {

    private static final String CANDIDATE = "candidate-snapshot";
    private static final String TOTAL = "CartTest > totals";
    private static final String PAY = "CheckoutTest > pays";
    private static final String LEGACY = "CartTest > legacy";
    private static final String RECEIPT = "CheckoutTest > receipt";

    @Test
    void greenBindsTheObservedRunsToTheCandidateWhenEveryRedTestNowPasses() {
        TestRun shopRed = red(outcome(TOTAL, TestRun.FAILED), outcome(PAY, "errored"),
                outcome(LEGACY, TestRun.PASSED), outcome(RECEIPT, "skipped"));
        TestRun billingRed = red("billing", outcome(TOTAL, TestRun.FAILED));
        TestRun shopBuild = passed("shop", "core", outcome(TOTAL, TestRun.PASSED), outcome(PAY, TestRun.PASSED),
                outcome(RECEIPT, "skipped"));
        TestRun billingBuild = passed("billing", "core", outcome(TOTAL, TestRun.PASSED));
        List<TestRun> observed = List.of(billingBuild, shopBuild);

        assertThat(DeliveryBuild.check(CANDIDATE, List.of(shopRed, billingRed), observed))
                .isEqualTo(new DeliveryBuild(CANDIDATE, DeliveryBuild.Status.GREEN, observed, List.of()));
    }

    @Test
    void noReviewedRedRunCannotBeVerifiedEvenIfTheBuildPasses() {
        TestRun build = passed("shop", "core", outcome(TOTAL, TestRun.PASSED));

        assertThat(DeliveryBuild.check(CANDIDATE, List.of(), List.of(build)))
                .isEqualTo(new DeliveryBuild(CANDIDATE, DeliveryBuild.Status.UNVERIFIED, List.of(build),
                        List.of("No reviewed RED runs to verify")));
    }

    @Test
    void passingTheSameTestInAnotherCheckoutOrUnitDoesNotReplaceAMissingBuild() {
        TestRun red = red(outcome(TOTAL, TestRun.FAILED));
        List<TestRun> builds = List.of(passed("billing", "core", outcome(TOTAL, TestRun.PASSED)),
                passed("shop", "support", outcome(TOTAL, TestRun.PASSED)));

        assertThat(DeliveryBuild.check(CANDIDATE, List.of(red), builds))
                .isEqualTo(new DeliveryBuild(CANDIDATE, DeliveryBuild.Status.UNVERIFIED, builds,
                        List.of("No build ran for shop core")));
    }

    @Test
    void anUnavailableBuildKeepsTheHostReasonAndAnyProblemsFromOtherUnits() {
        TestRun shopRed = red(outcome(TOTAL, TestRun.FAILED));
        TestRun billingRed = red("billing", outcome(PAY, TestRun.FAILED));
        TestRun unavailable = TestRun.unverified("shop", "core", TestRun.BUILD, List.of("Maven is not installed"));
        TestRun billingBuild = passed("billing", "core", outcome(TOTAL, TestRun.PASSED));
        List<TestRun> observed = List.of(unavailable, billingBuild);

        DeliveryBuild result = DeliveryBuild.check(CANDIDATE, List.of(shopRed, billingRed), observed);

        assertThat(result.status()).isEqualTo(DeliveryBuild.Status.UNVERIFIED);
        assertThat(result.runs()).containsExactlyElementsOf(observed);
        assertThat(result.problems()).containsExactly("shop core: not run here (Maven is not installed)",
                "Previously failing test did not pass: " + PAY);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedBuilds")
    void buildHealthIsRequiredEvenWhenAnOutcomeSaysTheRedTestPassed(String reason, TestRun build) {
        TestRun red = red(outcome(TOTAL, TestRun.FAILED));

        DeliveryBuild result = DeliveryBuild.check(CANDIDATE, List.of(red), List.of(build));

        assertThat(result.status()).as(reason).isEqualTo(DeliveryBuild.Status.REVISE);
        assertThat(result.problems()).containsExactly(build.output().isBlank() ? build.summary()
                : build.summary() + ": " + build.output());
    }

    private static Stream<Arguments> rejectedBuilds() {
        return Stream.of(
                Arguments.of("failed build reports its diagnostic",
                        build(TestRun.FAILED, true, 1, 2, 0, 0, 0, "configured coverage check failed")),
                Arguments.of("uncompiled build", build(TestRun.PASSED, false, 0, 2, 0, 0, 0, "")),
                Arguments.of("nonzero exit code", build(TestRun.PASSED, true, 1, 2, 0, 0, 0, "")),
                Arguments.of("unknown exit code", build(TestRun.PASSED, true, null, 2, 0, 0, 0, "")),
                Arguments.of("no tests executed", build(TestRun.PASSED, true, 0, 0, 0, 0, 0, "")),
                Arguments.of("all tests skipped", build(TestRun.PASSED, true, 0, 2, 0, 0, 2, "")),
                Arguments.of("test failures", build(TestRun.PASSED, true, 0, 2, 1, 0, 0, "")),
                Arguments.of("test errors", build(TestRun.PASSED, true, 0, 2, 0, 1, 0, "")));
    }

    @Test
    void aSuccessfulExitWithNoFreshOutcomesIsNotProofTheRedTestPassed() {
        TestRun red = red(outcome(TOTAL, TestRun.FAILED));
        TestRun noFreshOutcomes = new TestRun("shop", "core", TestRun.BUILD, TestRun.PASSED, true, 0, 1, 0, 0,
                0, List.of(), "");

        assertRedTestDidNotPass(red, noFreshOutcomes);
    }

    @Test
    void aDisappearedTestCannotBeReplacedByAnotherTestPassing() {
        TestRun red = red(outcome(TOTAL, TestRun.FAILED));
        TestRun differentTest = passed("shop", "core", outcome("OtherCartTest > totals", TestRun.PASSED));

        assertRedTestDidNotPass(red, differentTest);
    }

    @Test
    void aSkippedRedTestDoesNotCountEvenWhenOtherTestsPass() {
        TestRun red = red(outcome(TOTAL, TestRun.FAILED));
        TestRun skipped = passed("shop", "core", outcome(TOTAL, "skipped"), outcome(PAY, TestRun.PASSED));

        assertRedTestDidNotPass(red, skipped);
    }

    @Test
    void duplicateRedIdentitiesRequireAMatchingNumberOfPassingOutcomes() {
        TestRun duplicateRed = red(outcome(TOTAL, TestRun.FAILED), outcome(TOTAL, "errored"));

        assertRedTestDidNotPass(duplicateRed, passed("shop", "core", outcome(TOTAL, TestRun.PASSED),
                outcome(TOTAL, "skipped"), outcome(PAY, TestRun.PASSED)));
        assertThat(DeliveryBuild.check(CANDIDATE, List.of(duplicateRed),
                List.of(passed("shop", "core", outcome(TOTAL, TestRun.PASSED), outcome(TOTAL, TestRun.PASSED)))))
                .satisfies(result -> {
                    assertThat(result.status()).isEqualTo(DeliveryBuild.Status.GREEN);
                    assertThat(result.problems()).isEmpty();
                });
    }

    private static void assertRedTestDidNotPass(TestRun red, TestRun build) {
        DeliveryBuild result = DeliveryBuild.check(CANDIDATE, List.of(red), List.of(build));

        assertThat(result.status()).isEqualTo(DeliveryBuild.Status.REVISE);
        assertThat(result.problems()).containsExactly("Previously failing test did not pass: " + TOTAL);
    }

    private static TestRun red(TestRun.Outcome... outcomes) {
        return red("shop", outcomes);
    }

    private static TestRun red(String repository, TestRun.Outcome... outcomes) {
        List<TestRun.Outcome> reported = List.of(outcomes);
        return new TestRun(repository, "core", TestRun.RED, TestRun.FAILED, true, 1, reported.size(),
                count(reported, TestRun.FAILED), count(reported, "errored"), count(reported, "skipped"), reported, "");
    }

    private static TestRun passed(String repository, String unit, TestRun.Outcome... outcomes) {
        List<TestRun.Outcome> reported = List.of(outcomes);
        return new TestRun(repository, unit, TestRun.BUILD, TestRun.PASSED, true, 0, reported.size(), 0, 0,
                count(reported, "skipped"), reported, "");
    }

    private static TestRun build(String status, boolean compiled, Integer exitCode, int tests, int failures, int errors,
            int skipped, String output) {
        return new TestRun("shop", "core", TestRun.BUILD, status, compiled, exitCode, tests, failures, errors, skipped,
                List.of(outcome(TOTAL, TestRun.PASSED)), output);
    }

    private static TestRun.Outcome outcome(String test, String result) {
        return new TestRun.Outcome(test, result, "", "", "");
    }

    private static int count(List<TestRun.Outcome> outcomes, String result) {
        return (int) outcomes.stream().filter(outcome -> outcome.outcome().equals(result)).count();
    }
}
