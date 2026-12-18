package com.davidparry.factory.domain.testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryId;

import static org.assertj.core.api.Assertions.assertThat;

class TestRunTest {

    private static TestRun run(String kind, String status, String unit, TestRun.Outcome... outcomes) {
        return new TestRun("shop", unit, kind, status, true, 0, outcomes.length, 0, 0, 0, List.of(outcomes), "");
    }

    private static TestRun.Outcome outcome(String test, String outcome) {
        return new TestRun.Outcome(test, outcome, "", "", "");
    }

    @Test
    void theBaselineIsTheNewestBaselineOrSetupRunOfTheUnitThatRanHere() {
        TestingFixtures fixtures = new TestingFixtures();
        TestRun baseline = run(TestRun.BASELINE, TestRun.PASSED, ".");
        TestRun setup = run(TestRun.SETUP, TestRun.FAILED, ".");
        fixtures.record(MemoryId.TEST_RUNS, baseline);
        assertThat(TestRun.baseline(fixtures.board(), "shop", ".")).contains(baseline);

        fixtures.record(MemoryId.TEST_RUNS, setup)
            .record(MemoryId.TEST_RUNS, run(TestRun.RED, TestRun.FAILED, "."))
            .record(MemoryId.TEST_RUNS, run(TestRun.SETUP, TestRun.PASSED, "api"))
            .record(MemoryId.TEST_RUNS, new TestRun("billing", ".", TestRun.SETUP, TestRun.PASSED, true, 0, 0, 0, 0, 0,
                    List.of(), ""))
            .record(MemoryId.TEST_RUNS, TestRun.unverified("shop", ".", TestRun.SETUP, List.of("no JDK")));

        assertThat(TestRun.baseline(fixtures.board(), "shop", ".")).contains(setup);
        assertThat(TestRun.baseline(fixtures.board(), "shop", "web")).isEmpty();
        assertThat(TestRun.recorded(fixtures.board())).hasSize(6);
    }

    @Test
    void aNewFailureIsOneThatDidNotFailBefore() {
        TestRun before = run(TestRun.BASELINE, TestRun.FAILED, ".", outcome("A > a", "passed"),
                outcome("A > b", "failed"), outcome("A > c", "errored"));
        TestRun.Outcome regressed = outcome("A > a", "errored");
        TestRun.Outcome added = outcome("B > d", "failed");
        TestRun now = run(TestRun.RED, TestRun.FAILED, ".", regressed, outcome("A > b", "failed"),
                outcome("A > c", "errored"), added, outcome("B > e", "skipped"));

        assertThat(now.newFailures(before)).containsExactly(regressed, added);
        assertThat(now.newFailures(null)).hasSize(4);
    }

    @Test
    void theSummaryNamesTheUnitTheStatusAndTheCounts() {
        assertThat(new TestRun("shop", "api", TestRun.RED, TestRun.FAILED, true, 1, 4, 2, 1, 0, null, null).summary())
            .isEqualTo("shop api: failed, 4 tests, 2 failed, 1 errors, 0 skipped");
        assertThat(new TestRun("", ".", TestRun.RED, TestRun.BROKEN, false, 1, 0, 0, 0, 0, List.of(), "").summary())
            .isEqualTo(".: broken, 0 tests, 0 failed, 0 errors, 0 skipped, did not compile");
        assertThat(TestRun.unverified("shop", ".", TestRun.RED, List.of("runs are off", "no JDK")).summary())
            .isEqualTo("shop .: not run here (runs are off; no JDK)");
    }

    @Test
    void anOutcomeSplitsItsClassFromItsNameAndKnowsHowItEnded() {
        TestRun.Outcome method = new TestRun.Outcome("com.shop.CartTest > adds", "failed", "x", "y", "z");
        TestRun.Outcome scenario = new TestRun.Outcome("Add an item", "errored", null, null, null);

        assertThat(method.className()).isEqualTo("com.shop.CartTest");
        assertThat(method.name()).isEqualTo("adds");
        assertThat(scenario.className()).isEmpty();
        assertThat(scenario.name()).isEqualTo("Add an item");
        assertThat(method.failed()).isTrue();
        assertThat(scenario.failed()).isTrue();
        assertThat(scenario.passed()).isFalse();
        assertThat(outcome("t", "passed").passed()).isTrue();
        assertThat(outcome("t", "skipped").failed()).isFalse();
        assertThat(new TestRun.Outcome(null, null, null, null, null)).isEqualTo(new TestRun.Outcome("", "", "", "", ""));
        assertThat(new TestRun(null, null, null, null, false, null, 0, 0, 0, 0, null, null))
            .isEqualTo(new TestRun("", "", "", "", false, null, 0, 0, 0, 0, List.of(), ""));
    }
}
