package com.davidparry.factory.domain.testing;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static com.davidparry.factory.domain.testing.TestingFixtures.unit;
import static org.assertj.core.api.Assertions.assertThat;

class RedCheckTest {

    private static final String UNSUPPORTED = "java.lang.UnsupportedOperationException";

    private static final String ASSERTION = "org.opentest4j.AssertionFailedError";

    private static final List<RedCheck.Expected> EXPECTED = List.of(
            RedCheck.Expected.testClass("com.shop.CheckoutTest", List.of("REQ-1")),
            RedCheck.Expected.scenario("Pay in full", "REQ-2"));

    private static final TestRun BASELINE = run(TestRun.BASELINE, TestRun.PASSED,
            outcome("com.shop.CartTest > adds", "passed", "", ""),
            outcome("com.shop.CartTest > flaky", "failed", ASSERTION, "expected 1"));

    private static TestRun run(String kind, String status, TestRun.Outcome... outcomes) {
        return new TestRun("shop", ".", kind, status, true, 1, outcomes.length, 0, 0, 0, List.of(outcomes), "");
    }

    private static TestRun red(TestRun.Outcome... outcomes) {
        return run(TestRun.RED, TestRun.FAILED, outcomes);
    }

    private static TestRun.Outcome outcome(String test, String outcome, String type, String message) {
        return new TestRun.Outcome(test, outcome, type, message, "");
    }

    private static TestRun.Outcome adds() {
        return outcome("com.shop.CartTest > adds", "passed", "", "");
    }

    private static TestRun.Outcome pays() {
        return outcome("com.shop.CheckoutTest > pays", "failed", ASSERTION, "expected: 5 but was: 0");
    }

    private static TestRun.Outcome scenario() {
        return outcome("Pay > Pay in full", "errored", UNSUPPORTED, "not implemented: Checkout.pay");
    }

    @Test
    void everyWrittenTestFailingForTheMissingCodeWithNoNewFailureIsRed() {
        TestRun.Outcome nested = outcome("com.shop.CheckoutTest$Refunds > refunds", "errored",
                "java.lang.IllegalStateException", "wrapped: not implemented: Checkout.refund");
        TestRun.Outcome stillFlaky = outcome("com.shop.CartTest > flaky", "failed", ASSERTION, "expected 1");

        RedCheck.Verdict verdict = RedCheck.judge(BASELINE, red(pays(), nested, scenario(), adds(), stillFlaky), EXPECTED);

        assertThat(verdict).isEqualTo(new RedCheck.Verdict(RedCheck.Status.RED, List.of()));
        assertThat(verdict.red()).isTrue();
    }

    @Test
    void aRunThatCouldNotHappenHereIsForAPersonToConfirm() {
        RedCheck.Verdict verdict = RedCheck.judge(null, TestRun.unverified("shop", ".", TestRun.RED,
                List.of("runs are off")), EXPECTED);

        assertThat(verdict.status()).isEqualTo(RedCheck.Status.UNVERIFIED);
        assertThat(verdict.problems()).containsExactly("this host cannot run the tests: runs are off");
        assertThat(verdict.red()).isFalse();
        assertThat(RedCheck.judge(null, run(TestRun.RED, TestRun.UNVERIFIED), EXPECTED).problems())
            .containsExactly("this host cannot run the tests");
    }

    @Test
    void aRunThatEndedWithoutTestResultsIsNotRed() {
        assertThat(RedCheck.judge(null, new TestRun("shop", ".", TestRun.RED, TestRun.FAILED, false, 1, 0, 0, 0, 0,
                List.of(), "error: cannot find symbol"), EXPECTED))
            .isEqualTo(new RedCheck.Verdict(RedCheck.Status.NOT_RED, List.of("the build did not compile")));
        assertThat(RedCheck.judge(null, new TestRun("shop", ".", TestRun.RED, TestRun.BROKEN, false, 1, 0, 0, 0, 0,
                List.of(), "error: cannot find symbol"), EXPECTED))
            .isEqualTo(new RedCheck.Verdict(RedCheck.Status.NOT_RED, List.of("the build did not compile, so no test ran")));
        assertThat(RedCheck.judge(null, run(TestRun.RED, TestRun.BROKEN), EXPECTED).problems())
            .containsExactly("the build broke before its tests finished");
        assertThat(RedCheck.judge(null, run(TestRun.RED, TestRun.TIMEOUT), EXPECTED).problems())
            .containsExactly("the run passed its time limit and was stopped");
        assertThat(RedCheck.judge(null, run(TestRun.RED, TestRun.NO_TESTS), EXPECTED).problems())
            .containsExactly("the build ran no test");
        assertThat(RedCheck.judge(null, run(TestRun.RED, "exploded"), EXPECTED).problems())
            .containsExactly("the run ended as exploded");
        assertThat(RedCheck.judge(null, run(TestRun.RED, ""), EXPECTED).problems())
            .containsExactly("the run ended as nothing");
    }

    @Test
    void aWrittenTestThatPassedWasSkippedOrDidNotRunIsAProblem() {
        RedCheck.Verdict passed = RedCheck.judge(BASELINE, run(TestRun.RED, TestRun.PASSED,
                outcome("com.shop.CheckoutTest > pays", "passed", "", ""), adds()), EXPECTED);

        assertThat(passed.status()).isEqualTo(RedCheck.Status.NOT_RED);
        assertThat(passed.problems()).containsExactly(
                "every test passed, so none waits on the missing production code",
                "com.shop.CheckoutTest > pays passed before the production code exists",
                "the scenario \"Pay in full\" did not run",
                "REQ-1 has no test that fails for the missing production code",
                "REQ-2 has no test that fails for the missing production code");

        assertThat(RedCheck.judge(BASELINE, red(pays(), outcome("Pay > Pay in full", "skipped", "", "")), EXPECTED)
            .problems()).containsExactly("Pay > Pay in full was skipped",
                    "REQ-2 has no test that fails for the missing production code");
        assertThat(RedCheck.judge(BASELINE, red(scenario()), EXPECTED).problems())
            .containsExactly("com.shop.CheckoutTest did not run",
                    "REQ-1 has no test that fails for the missing production code");
    }

    @Test
    void aFailureForAnyOtherReasonIsAMistakeInTheTest() {
        RedCheck.Verdict verdict = RedCheck.judge(BASELINE, red(
                outcome("com.shop.CheckoutTest > pays", "errored", "java.lang.NullPointerException", "cart is null"),
                outcome("com.shop.CheckoutTest > totals", "errored", "", ""),
                outcome("com.shop.CheckoutTest > ships", "errored", UNSUPPORTED, ""), scenario()), EXPECTED);

        assertThat(verdict.problems()).containsExactly(
                "com.shop.CheckoutTest > pays failed with java.lang.NullPointerException: cart is null, not for the "
                        + "missing production code",
                "com.shop.CheckoutTest > totals failed with no exception type, not for the missing production code",
                "com.shop.CheckoutTest > ships failed with java.lang.UnsupportedOperationException, not for the "
                        + "missing production code",
                "REQ-1 has no test that fails for the missing production code");
    }

    @Test
    void aFailureThatStartedFromAStubsThrowIsTheMissingCodeAndAnyOtherIsNamedWithWhatItStartedFrom() {
        String invoke = "io.cucumber.core.exception.CucumberException";
        String step = "Could not invoke step [a cart holding {int} items]";
        TestRun.Outcome uncreated = new TestRun.Outcome("Pay > Pay in full", "errored", invoke, step,
                UNSUPPORTED + ": not implemented: Checkout");
        String missingBean = "org.springframework.beans.factory.NoSuchBeanDefinitionException: No qualifying bean";
        TestRun.Outcome unwired = new TestRun.Outcome("Pay > Pay in full", "errored", invoke, step, missingBean);

        assertThat(RedCheck.judge(BASELINE, red(pays(), uncreated), EXPECTED))
            .as("step definitions that could not be created, since a stub's constructor throws")
            .isEqualTo(new RedCheck.Verdict(RedCheck.Status.RED, List.of()));
        assertThat(RedCheck.judge(BASELINE, red(pays(), unwired), EXPECTED).problems()).containsExactly(
                "Pay > Pay in full failed with " + invoke + ": " + step + ", caused by " + missingBean
                        + ", not for the missing production code",
                "REQ-2 has no test that fails for the missing production code");
    }

    @Test
    void aTestTheStepDidNotWriteThatStartsFailingIsARegression() {
        TestRun.Outcome regressed = outcome("com.shop.CartTest > adds", "failed", ASSERTION, "expected 2");

        assertThat(RedCheck.judge(BASELINE, red(pays(), scenario(), regressed), EXPECTED).problems())
            .containsExactly("com.shop.CartTest > adds fails now and did not before these tests");
        assertThat(RedCheck.judge(null, red(pays(), scenario(), outcome("com.shop.CartTest > flaky", "failed", ASSERTION,
                "expected 1")), EXPECTED).problems())
            .containsExactly("com.shop.CartTest > flaky fails now and did not before these tests");
        assertThat(RedCheck.judge(BASELINE, red(adds()), List.of()).problems())
            .containsExactly("the step wrote no test");
    }

    @Test
    void declaringAnExistingTestDoesNotTurnItsFailureIntoNewRed() {
        TestRun.Outcome old = outcome("com.shop.CartTest > flaky", "failed", ASSERTION, "expected 1");
        TestRun.Outcome regressed = outcome("com.shop.CartTest > adds", "failed", ASSERTION, "expected 2");
        List<RedCheck.Expected> declared = List.of(RedCheck.Expected.testClass("com.shop.CartTest", List.of("REQ-1")));

        assertThat(RedCheck.judge(BASELINE, red(old, regressed), declared).problems()).containsExactly(
                old.test() + " already ran before the draft; it is not a new test",
                regressed.test() + " already ran before the draft; it is not a new test",
                "REQ-1 has no test that fails for the missing production code");
    }

    @Test
    void theRightReasonIsAStubsThrowOrAFailedAssertion() {
        assertThat(RedCheck.rightReason(outcome("t", "failed", "org.opentest4j.MultipleFailuresError", ""))).isTrue();
        assertThat(RedCheck.rightReason(outcome("t", "failed", "com.acme.MyAssertionError", ""))).isTrue();
        assertThat(RedCheck.rightReason(outcome("t", "failed", "com.acme.CustomAssertionFailedError", ""))).isTrue();
        assertThat(RedCheck.rightReason(outcome("t", "failed", "", "boom: not implemented: Cart.pay"))).isTrue();
        assertThat(RedCheck.rightReason(outcome("t", "failed", "java.lang.IllegalStateException", "boom"))).isFalse();
    }

    @Test
    void aVerdictNamesTheFirstProblemsAndCountsTheRest() {
        List<String> many = IntStream.rangeClosed(1, RedCheck.PROBLEMS + 5).mapToObj(i -> "problem " + i).toList();

        assertThat(new RedCheck.Verdict(RedCheck.Status.NOT_RED, many).problems()).hasSize(RedCheck.PROBLEMS + 1)
            .endsWith("problem " + RedCheck.PROBLEMS, "and 5 more");
        assertThat(new RedCheck.Verdict(RedCheck.Status.RED, null).problems()).isEmpty();
    }

    @Test
    void anExpectedClassMatchesItsMethodsAndNestedClassesAndAScenarioMatchesItsName() {
        RedCheck.Expected checkout = RedCheck.Expected.testClass("com.shop.CheckoutTest", List.of("REQ-1"));
        RedCheck.Expected scenario = RedCheck.Expected.scenario("Pay in full", "REQ-2");

        assertThat(checkout.matches(pays())).isTrue();
        assertThat(checkout.matches(outcome("com.shop.CheckoutTest$Refunds > refunds", "failed", "", ""))).isTrue();
        assertThat(checkout.matches(outcome("com.shop.CheckoutTests > pays", "failed", "", ""))).isFalse();
        assertThat(scenario.matches(scenario())).isTrue();
        assertThat(scenario.matches(outcome("Pay in full", "failed", "", ""))).isTrue();
        assertThat(scenario.matches(pays())).isFalse();
        assertThat(new RedCheck.Expected(null, false, null)).isEqualTo(new RedCheck.Expected("", false, Set.of()));
    }

    @Test
    void theExpectedTestsAreTheTaggedFilesAndTheScenariosOfTheUnitJudged() {
        ProjectFacts facts = TestingFixtures.facts(unit(".", "com.shop", List.of(), List.of(), true),
                unit("api", "com.shop", List.of(), List.of(), true));
        ProjectFacts.Target root = facts.target("shop", ".").orElseThrow();
        RedTests tests = new RedTests(List.of(
                new RedTests.TestFile("", ".", "src/test/java/com/shop/CheckoutTest.java",
                        "@Tag(\"REQ-1\") @Tag(\"REQ-2\")", List.of("REQ-1", "REQ-2")),
                new RedTests.TestFile("", ".", "src/test/java/com/shop/cucumber/Steps.java", "class Steps {}",
                        List.of("REQ-1")),
                new RedTests.TestFile("", "api", "src/test/java/com/shop/ApiTest.java", "@Tag(\"REQ-1\")",
                        List.of("REQ-1")),
                new RedTests.TestFile("", "web", "src/test/java/com/shop/WebTest.java", "@Tag(\"REQ-1\")",
                        List.of("REQ-1")),
                new RedTests.TestFile("", ".", "test/com/shop/OddTest.java", "@Tag(\"REQ-1\")", List.of("REQ-1"))),
                List.of(), null);
        ScenarioDraft draft = new ScenarioDraft(List.of(
                new ScenarioDraft.Feature("", ".", "src/test/resources/features/pay.feature", "Pay",
                        List.of(new ScenarioDraft.Scenario("REQ-2", 1, "Pay in full", List.of()))),
                new ScenarioDraft.Feature("", "api", "src/test/resources/features/api.feature", "Api",
                        List.of(new ScenarioDraft.Scenario("REQ-1", 1, "Call", List.of())))));

        assertThat(RedCheck.expected(facts, root, tests, draft)).containsExactly(
                RedCheck.Expected.testClass("com.shop.CheckoutTest", List.of("REQ-1", "REQ-2")),
                RedCheck.Expected.scenario("Pay in full", "REQ-2"));
    }
}
