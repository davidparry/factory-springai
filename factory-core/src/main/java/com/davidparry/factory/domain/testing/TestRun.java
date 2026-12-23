package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * One run of a unit's tests, as the spec server's {@code run_tests} reported it: why the factory ran
 * it, how it ended, whether the build compiled, the counts, each test's outcome, and for a run that
 * broke or was stopped the end of its output. Where the host cannot run the tests, nothing ran and the
 * status is {@link #UNVERIFIED}, so a person runs them and confirms. The exit code is null when the
 * run was stopped or did not start.
 */
public record TestRun(String repository, String unit, String kind, String status, boolean compiled,
        @Nullable Integer exitCode, int tests, int failures, int errors, int skipped, List<Outcome> outcomes,
        String output) {

    /** The run before the setup step changed anything. */
    public static final String BASELINE = "baseline";

    /** The run after the setup step's recipes, which has to compile and keep every test that passed. */
    public static final String SETUP = "setup";

    /** The run of the unit step's tests, which has to be RED for the missing production code. */
    public static final String RED = "red";

    /** The build/check on the applied production candidate. */
    public static final String BUILD = "build";

    public static final String PASSED = "passed";

    public static final String FAILED = "failed";

    /** The build broke before its tests finished, by not compiling for instance. */
    public static final String BROKEN = "broken";

    public static final String NO_TESTS = "no-tests";

    public static final String TIMEOUT = "timeout";

    /** Nothing ran: test runs are off on this host, or it lacks the build tool. */
    public static final String UNVERIFIED = "unverified";

    public TestRun {
        repository = repository == null ? "" : repository;
        unit = unit == null ? "" : unit;
        kind = kind == null ? "" : kind;
        status = status == null ? "" : status;
        outcomes = outcomes == null ? List.of() : List.copyOf(outcomes);
        output = output == null ? "" : output;
    }

    /** A run that did not happen here, for the reasons the host gave. */
    public static TestRun unverified(String repository, String unit, String kind, List<String> missing) {
        return new TestRun(repository, unit, kind, UNVERIFIED, false, null, 0, 0, 0, 0, List.of(),
                String.join("; ", missing));
    }

    /** Every run the factory recorded on {@code board}, oldest first. */
    public static List<TestRun> recorded(BoardView board) {
        return board.all(MemoryId.TEST_RUNS, TestRun.class);
    }

    /**
     * What a later run of {@code unit} in {@code repository} is compared with: the newest setup run,
     * or the baseline when setup changed nothing. Empty when neither ran here.
     */
    public static Optional<TestRun> baseline(BoardView board, String repository, String unit) {
        TestRun found = null;
        for (TestRun run : recorded(board)) {
            boolean before = BASELINE.equals(run.kind()) || SETUP.equals(run.kind());
            if (before && run.repository().equals(repository) && run.unit().equals(unit)
                    && !UNVERIFIED.equals(run.status())) {
                found = run;
            }
        }
        return Optional.ofNullable(found);
    }

    /**
     * The tests that fail or error in this run and did not in {@code before}, where they passed or did
     * not run; with no run before, every test that fails. A report lists the tests that did not pass
     * first, so this holds for a run too large for its report to list every pass.
     */
    public List<Outcome> newFailures(@Nullable TestRun before) {
        Set<String> failedBefore = new HashSet<>();
        if (before != null) {
            before.outcomes().stream().filter(Outcome::failed).forEach(outcome -> failedBefore.add(outcome.test()));
        }
        List<Outcome> found = new ArrayList<>();
        for (Outcome outcome : this.outcomes) {
            if (outcome.failed() && !failedBefore.contains(outcome.test())) {
                found.add(outcome);
            }
        }
        return List.copyOf(found);
    }

    /** One line for the board and a person's page: the unit, the status and the counts. */
    public String summary() {
        String where = this.repository.isEmpty() ? this.unit : this.repository + " " + this.unit;
        if (UNVERIFIED.equals(this.status)) {
            return where + ": not run here (" + this.output + ")";
        }
        return where + ": " + this.status + ", " + this.tests + " tests, " + this.failures + " failed, " + this.errors
                + " errors, " + this.skipped + " skipped" + (this.compiled ? "" : ", did not compile");
    }

    /**
     * One test's outcome: {@code passed}, {@code failed}, {@code errored} or {@code skipped}, and for a
     * failure its exception type, the first line of its message and, when it wraps another exception,
     * the first line of the one its stack trace started from. The test is its class and its name,
     * joined by {@code " > "}, or the name alone when the report gave no class.
     */
    public record Outcome(String test, String outcome, String type, String message, String cause) {

        private static final String JOIN = " > ";

        public Outcome {
            test = test == null ? "" : test;
            outcome = outcome == null ? "" : outcome;
            type = type == null ? "" : type;
            message = message == null ? "" : message;
            cause = cause == null ? "" : cause;
        }

        /** The test's class, or an empty string when the report gave none. */
        public String className() {
            int cut = this.test.indexOf(JOIN);
            return cut < 0 ? "" : this.test.substring(0, cut);
        }

        /** The test's own name: a method, or a Cucumber scenario. */
        public String name() {
            int cut = this.test.indexOf(JOIN);
            return cut < 0 ? this.test : this.test.substring(cut + JOIN.length());
        }

        public boolean passed() {
            return PASSED.equals(this.outcome);
        }

        /** Whether the test failed an assertion or threw. */
        public boolean failed() {
            return FAILED.equals(this.outcome) || "errored".equals(this.outcome);
        }
    }
}
