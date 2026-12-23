package com.davidparry.factory.specmcp.project.runner;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.davidparry.factory.specmcp.catalog.Words;
import com.davidparry.factory.specmcp.project.Xml;

/**
 * The JUnit XML reports one run wrote: how many tests ran, failed, errored and were skipped, each test's
 * outcome with the first line of its failure and, when that failure wraps another, the first line of the
 * exception it started from, the first {@link #OUTCOMES} of them with those that did not pass ahead of
 * those that did, and the first {@link #DETAILS} failures as the phase log keeps them.
 */
final class Reports {

    static final int OUTCOMES = 200;

    static final int DETAILS = 20;

    static final int MESSAGE = 500;

    /**
     * How a stack trace starts each exception the one above it wraps. The causes of a suppressed
     * exception are indented, so only those at the start of a line follow the failure itself.
     */
    static final String CAUSED_BY = "Caused by: ";

    static final String PASSED = "passed";

    static final String FAILED = "failed";

    static final String ERRORED = "errored";

    static final String SKIPPED = "skipped";

    private final List<Map<String, Object>> unpassed = new ArrayList<>();

    private final List<Map<String, Object>> passed = new ArrayList<>();

    private final List<String> details = new ArrayList<>();

    private final List<String> failedTests = new ArrayList<>();

    private final List<String> passedTests = new ArrayList<>();

    private final Set<String> unpassedTests = new HashSet<>();

    private int tests;

    private int failures;

    private int errors;

    private int skipped;

    /** Add the test cases of the report {@code xml}; text that is not XML adds none. */
    void add(String xml) {
        Xml.parse(xml).ifPresent(root -> {
            NodeList cases = root.getElementsByTagName("testcase");
            for (int i = 0; i < cases.getLength(); i++) {
                add((Element) cases.item(i));
            }
        });
    }

    private void add(Element testcase) {
        String suite = testcase.getAttribute("classname");
        String test = (suite.isEmpty() ? "" : suite + " > ") + testcase.getAttribute("name");
        Optional<Element> failure = Xml.child(testcase, "failure");
        Optional<Element> error = Xml.child(testcase, "error");
        String outcome;
        if (failure.isPresent()) {
            outcome = FAILED;
            this.failures++;
        }
        else if (error.isPresent()) {
            outcome = ERRORED;
            this.errors++;
        }
        else if (Xml.child(testcase, "skipped").isPresent()) {
            outcome = SKIPPED;
            this.skipped++;
        }
        else {
            outcome = PASSED;
        }
        this.tests++;
        if (PASSED.equals(outcome)) {
            this.passedTests.add(test);
        }
        else {
            this.unpassedTests.add(test);
        }
        Optional<Element> problem = failure.or(() -> error);
        problem.ifPresent(found -> this.failedTests.add(test));
        Optional<String> message = problem.map(Reports::message);
        message.filter(found -> this.details.size() < DETAILS).ifPresent(found -> this.details.add(test + ": " + found));
        List<Map<String, Object>> kept = PASSED.equals(outcome) ? this.passed : this.unpassed;
        if (kept.size() < OUTCOMES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("test", test);
            row.put("outcome", outcome);
            problem.map(found -> found.getAttribute("type").strip()).filter(type -> !type.isEmpty())
                .ifPresent(type -> row.put("type", type));
            message.ifPresent(found -> row.put("message", found));
            problem.flatMap(Reports::cause).ifPresent(found -> row.put("cause", found));
            kept.add(row);
        }
    }

    private static String message(Element problem) {
        String message = problem.getAttribute("message");
        String text = message.isBlank() ? problem.getTextContent() : message;
        return capped(Words.trim(text).lines().findFirst().orElse(""));
    }

    /** The innermost exception the failure's stack trace names, type and message, when it wraps one. */
    private static Optional<String> cause(Element problem) {
        return problem.getTextContent().lines().filter(line -> line.startsWith(CAUSED_BY))
            .reduce((outer, inner) -> inner).map(line -> capped(Words.trim(line.substring(CAUSED_BY.length()))));
    }

    private static String capped(String line) {
        return line.length() > MESSAGE ? line.substring(0, MESSAGE) + "..." : line;
    }

    int tests() {
        return this.tests;
    }

    int failures() {
        return this.failures;
    }

    int errors() {
        return this.errors;
    }

    int skipped() {
        return this.skipped;
    }

    /** Every failure or error, including those left out of the diagnostics. */
    List<String> failedTests() {
        return this.failedTests.stream().sorted().toList();
    }

    /** All passing occurrences, except names that also had an unsuccessful occurrence. */
    List<String> passedTests() {
        return this.passedTests.stream().filter(test -> !this.unpassedTests.contains(test)).sorted().toList();
    }

    /** The outcomes, those that did not pass first, so a large run still shows every failure it can. */
    List<Map<String, Object>> outcomes() {
        List<Map<String, Object>> all = new ArrayList<>(this.unpassed);
        all.addAll(this.passed);
        return List.copyOf(all.subList(0, Math.min(OUTCOMES, all.size())));
    }

    /** The counts and failures as the phase log records a run. */
    Map<String, Object> run() {
        Map<String, Object> run = new LinkedHashMap<>();
        run.put("tests", this.tests);
        run.put("failures", this.failures);
        run.put("errors", this.errors);
        run.put("skipped", this.skipped);
        run.put("failureDetails", this.details);
        return run;
    }
}
