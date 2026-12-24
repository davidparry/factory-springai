package com.davidparry.factory.domain.testing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.jspecify.annotations.Nullable;

/**
 * Whether the run of the tests the unit step wrote is RED for the right reason, from that run, the
 * baseline before it and the tests the step declared. It is RED when the build compiled, every test
 * the step wrote ran and failed for the missing production code without having run in the baseline,
 * each requirement has such a test,
 * and every other test that fails failed in the baseline too. The missing code is a stub's
 * {@code UnsupportedOperationException("not implemented: ...")}, thrown or the exception a failure's
 * stack trace started from, as when step definitions cannot be created because a stub's constructor
 * throws, or a failed assertion; any other failure is a mistake in the test. A run that could not
 * happen here is {@link Status#UNVERIFIED}, for a person to confirm.
 */
public final class RedCheck {

    /** The start of what every stub throws, which marks a failure as the missing production code. */
    public static final String NOT_IMPLEMENTED = "not implemented: ";

    /** How many problems a verdict names; the rest are counted. */
    static final int PROBLEMS = 20;

    private static final Set<String> ASSERTIONS = Set.of("java.lang.AssertionError",
            "org.opentest4j.AssertionFailedError", "org.opentest4j.MultipleFailuresError",
            "org.assertj.core.error.AssertJMultipleFailuresError", "org.assertj.core.api.SoftAssertionError",
            "junit.framework.AssertionFailedError", "junit.framework.ComparisonFailure", "org.junit.ComparisonFailure");

    private RedCheck() {
    }

    /** How the run stands for the unit step. */
    public enum Status {
        RED, UNVERIFIED, NOT_RED
    }

    /** The verdict, with each reason the run is not RED, or why it could not run here. */
    public record Verdict(Status status, List<String> problems) {

        public Verdict {
            List<String> all = problems == null ? List.of() : problems;
            List<String> shown = new ArrayList<>(all.subList(0, Math.min(PROBLEMS, all.size())));
            if (all.size() > PROBLEMS) {
                shown.add("and " + (all.size() - PROBLEMS) + " more");
            }
            problems = List.copyOf(shown);
        }

        public boolean red() {
            return this.status == Status.RED;
        }
    }

    /**
     * A test the step wrote and the requirements it covers: a test class, which matches the outcomes of
     * its methods and nested classes, or a Cucumber scenario, which matches the outcome with its name.
     */
    public record Expected(String test, boolean scenario, Set<String> requirementIds) {

        public Expected {
            test = test == null ? "" : test;
            requirementIds = requirementIds == null ? Set.of() : Set.copyOf(requirementIds);
        }

        public static Expected testClass(String className, Collection<String> requirementIds) {
            return new Expected(className, false, Set.copyOf(requirementIds));
        }

        public static Expected scenario(String name, String requirementId) {
            return new Expected(name, true, Set.of(requirementId));
        }

        boolean matches(TestRun.Outcome outcome) {
            if (this.scenario) {
                return outcome.name().equals(this.test);
            }
            return outcome.className().equals(this.test) || outcome.className().startsWith(this.test + "$");
        }

        private String label() {
            return this.scenario ? "the scenario \"" + this.test + "\"" : this.test;
        }
    }

    /**
     * The tests the unit step wrote in {@code target}, from output its guard passed: each test file that
     * tags a requirement, as its class, and each scenario of {@code draft} in that unit.
     */
    public static List<Expected> expected(ProjectFacts facts, ProjectFacts.Target target, RedTests tests,
            ScenarioDraft draft) {
        List<Expected> found = new ArrayList<>();
        for (RedTests.TestFile file : tests.files()) {
            List<String> tagged = file.tagged();
            if (!tagged.isEmpty() && in(facts, target, file.repository(), file.unit())) {
                target.unit().layout().tests().stream().filter(root -> file.path().startsWith(root + "/")).findFirst()
                    .map(root -> file.path().substring(root.length() + 1, file.path().length() - ".java".length()))
                    .ifPresent(relative -> found.add(Expected.testClass(relative.replace('/', '.'), tagged)));
            }
        }
        for (ScenarioDraft.Placed placed : draft.scenarios()) {
            if (in(facts, target, placed.feature().repository(), placed.feature().unit())) {
                found.add(Expected.scenario(placed.scenario().name(), placed.scenario().requirementId()));
            }
        }
        return List.copyOf(found);
    }

    private static boolean in(ProjectFacts facts, ProjectFacts.Target target, String repository, String unit) {
        return facts.target(repository, unit).filter(target::equals).isPresent();
    }

    /** The verdict on {@code run}, against {@code baseline} when there is one, for the tests in {@code expected}. */
    public static Verdict judge(@Nullable TestRun baseline, TestRun run, List<Expected> expected) {
        List<String> problems = new ArrayList<>();
        switch (run.status()) {
            case TestRun.UNVERIFIED -> {
                return new Verdict(Status.UNVERIFIED, List.of(run.output().isEmpty() ? "this host cannot run the tests"
                        : "this host cannot run the tests: " + run.output()));
            }
            case TestRun.FAILED -> {
                if (!run.compiled()) {
                    return notRed("the build did not compile");
                }
            }
            case TestRun.PASSED -> problems.add("every test passed, so none waits on the missing production code");
            case TestRun.BROKEN -> {
                return notRed(run.compiled() ? "the build broke before its tests finished"
                        : "the build did not compile, so no test ran");
            }
            case TestRun.TIMEOUT -> {
                return notRed("the run passed its time limit and was stopped");
            }
            case TestRun.NO_TESTS -> {
                return notRed("the build ran no test");
            }
            default -> {
                return notRed("the run ended as " + (run.status().isEmpty() ? "nothing" : run.status()));
            }
        }
        if (expected.isEmpty()) {
            problems.add("the step wrote no test");
        }
        Set<String> declared = new TreeSet<>();
        Set<String> covered = new LinkedHashSet<>();
        Set<String> before = new LinkedHashSet<>();
        if (baseline != null) {
            baseline.outcomes().forEach(outcome -> before.add(outcome.test()));
        }
        for (Expected test : expected) {
            declared.addAll(test.requirementIds());
            List<TestRun.Outcome> outcomes = run.outcomes().stream().filter(test::matches).toList();
            if (outcomes.isEmpty()) {
                problems.add(test.label() + " did not run");
            }
            for (TestRun.Outcome outcome : outcomes) {
                if (outcome.passed()) {
                    problems.add(outcome.test() + " passed before the production code exists");
                }
                else if (!outcome.failed()) {
                    problems.add(outcome.test() + " was " + outcome.outcome());
                }
                else if (before.contains(outcome.test())) {
                    problems.add(outcome.test() + " already ran before the draft; it is not a new test");
                }
                else if (rightReason(outcome)) {
                    covered.addAll(test.requirementIds());
                }
                else {
                    problems.add(outcome.test() + " failed with " + described(outcome)
                            + ", not for the missing production code");
                }
            }
        }
        for (String id : declared) {
            if (!covered.contains(id)) {
                problems.add(id + " has no test that fails for the missing production code");
            }
        }
        for (TestRun.Outcome failure : run.newFailures(baseline)) {
            if (expected.stream().noneMatch(written -> written.matches(failure))) {
                problems.add(failure.test() + " fails now and did not before these tests");
            }
        }
        return problems.isEmpty() ? new Verdict(Status.RED, List.of()) : new Verdict(Status.NOT_RED, problems);
    }

    /** Whether {@code outcome} failed for the missing production code: a stub's throw, or an assertion. */
    static boolean rightReason(TestRun.Outcome outcome) {
        if (outcome.message().contains(NOT_IMPLEMENTED) || outcome.cause().contains(NOT_IMPLEMENTED)) {
            return true;
        }
        String type = outcome.type();
        return ASSERTIONS.contains(type) || type.endsWith("AssertionError") || type.endsWith("AssertionFailedError");
    }

    private static String described(TestRun.Outcome outcome) {
        String type = outcome.type().isEmpty() ? "no exception type" : outcome.type();
        String thrown = outcome.message().isEmpty() ? type : type + ": " + outcome.message();
        return outcome.cause().isEmpty() ? thrown : thrown + ", caused by " + outcome.cause();
    }

    private static Verdict notRed(String problem) {
        return new Verdict(Status.NOT_RED, List.of(problem));
    }
}
