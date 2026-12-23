package com.davidparry.factory.domain.delivery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.davidparry.factory.domain.testing.TestRun;

/** Machine evidence from the build/check step, tied to the exact candidate it ran on. */
public record DeliveryBuild(String fingerprint, Status status, List<TestRun> runs, List<String> problems) {

    public DeliveryBuild {
        runs = List.copyOf(runs);
        problems = List.copyOf(problems);
    }

    public enum Status {
        GREEN, REVISE, UNVERIFIED
    }

    /** A passing build is not sufficient if it stopped running any test proved RED. */
    public static DeliveryBuild check(String fingerprint, List<TestRun> red, List<TestRun> runs) {
        List<String> problems = new ArrayList<>();
        boolean unavailable = false;
        for (TestRun expected : red) {
            TestRun actual = runs.stream().filter(run -> run.repository().equals(expected.repository())
                    && run.unit().equals(expected.unit())).findFirst().orElse(null);
            if (actual == null || TestRun.UNVERIFIED.equals(actual.status())) {
                unavailable = true;
                problems.add(actual == null ? "No build ran for " + expected.repository() + " " + expected.unit()
                        : actual.summary());
                continue;
            }
            if (!TestRun.PASSED.equals(actual.status()) || !actual.compiled()
                    || !Integer.valueOf(0).equals(actual.exitCode()) || actual.tests() <= actual.skipped()
                    || actual.failures() != 0 || actual.errors() != 0) {
                problems.add(actual.summary() + (actual.output().isBlank() ? "" : ": " + actual.output()));
                continue;
            }
            Map<String, Integer> passed = new HashMap<>();
            actual.outcomes().stream().filter(TestRun.Outcome::passed)
                    .forEach(outcome -> passed.merge(outcome.test(), 1, Integer::sum));
            for (TestRun.Outcome outcome : expected.outcomes()) {
                if (outcome.failed() && passed.merge(outcome.test(), -1, Integer::sum) < 0) {
                    problems.add("Previously failing test did not pass: " + outcome.test());
                }
            }
        }
        if (red.isEmpty()) {
            unavailable = true;
            problems.add("No reviewed RED runs to verify");
        }
        return new DeliveryBuild(fingerprint, unavailable ? Status.UNVERIFIED
                : problems.isEmpty() ? Status.GREEN : Status.REVISE, runs, problems);
    }
}
