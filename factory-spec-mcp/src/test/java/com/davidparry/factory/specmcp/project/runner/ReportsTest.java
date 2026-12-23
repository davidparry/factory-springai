package com.davidparry.factory.specmcp.project.runner;

import java.util.List;
import java.util.Map;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReportsTest {

    @Test
    void eachTestCaseCountsByItsOutcomeAndAFailureKeepsTheFirstLineOfItsMessage() {
        Reports reports = new Reports();
        reports.add("""
                <testsuite name="com.shop.CartTest">
                  <testcase classname="com.shop.CartTest" name="adds"/>
                  <testcase classname="com.shop.CartTest" name="pays">
                    <failure message="expected: 2 but was: 1" type="AssertionFailedError">stack</failure>
                  </testcase>
                  <testcase classname="com.shop.CartTest" name="ships">
                    <error type="java.lang.UnsupportedOperationException">
                      java.lang.UnsupportedOperationException: not implemented: Cart.ship
                        at com.shop.Cart.ship(Cart.java:9)
                    </error>
                  </testcase>
                  <testcase classname="com.shop.CartTest" name="later"><skipped/></testcase>
                  <testcase name="Add an item"/>
                </testsuite>
                """);
        reports.add("not a report");

        assertThat(reports.tests()).isEqualTo(5);
        assertThat(reports.failures()).isEqualTo(1);
        assertThat(reports.errors()).isEqualTo(1);
        assertThat(reports.skipped()).isEqualTo(1);
        assertThat(reports.outcomes()).containsExactly(
                Map.of("test", "com.shop.CartTest > pays", "outcome", "failed", "type", "AssertionFailedError",
                        "message", "expected: 2 but was: 1"),
                Map.of("test", "com.shop.CartTest > ships", "outcome", "errored", "type",
                        "java.lang.UnsupportedOperationException", "message",
                        "java.lang.UnsupportedOperationException: not implemented: Cart.ship"),
                Map.of("test", "com.shop.CartTest > later", "outcome", "skipped"),
                Map.of("test", "com.shop.CartTest > adds", "outcome", "passed"),
                Map.of("test", "Add an item", "outcome", "passed"));
        assertThat(reports.run()).isEqualTo(Map.of("tests", 5, "failures", 1, "errors", 1, "skipped", 1,
                "failureDetails", List.of("com.shop.CartTest > pays: expected: 2 but was: 1",
                        "com.shop.CartTest > ships: java.lang.UnsupportedOperationException: not implemented: Cart.ship")));
    }

    @Test
    void aFailureThatWrapsAnotherKeepsTheExceptionItsStackTraceStartedFrom() {
        String cut = "java.lang.IllegalStateException: " + "x".repeat(Reports.MESSAGE);
        Reports reports = new Reports();
        reports.add("""
                <testsuite name="RunCucumberTest">
                <testcase classname="RunCucumberTest" name="Adopt an available pet">
                <error message="Could not invoke step [a pet named {string}]" type="io.cucumber.core.exception.CucumberException">
                io.cucumber.core.exception.CucumberException: Could not invoke step [a pet named {string}]
                \tat io.cucumber.core.runner.PickleStepDefinitionMatch.couldNotInvokeStep(PickleStepDefinitionMatch.java:120)
                \tSuppressed: java.lang.IllegalStateException: the scenario's cleanup failed too
                \tCaused by: java.lang.IllegalArgumentException: what the suppressed exception wraps
                Caused by: org.springframework.beans.factory.BeanCreationException: Error creating bean
                Caused by: java.lang.UnsupportedOperationException: not implemented: PetCatalog
                \tat com.shop.PetCatalog.create(PetCatalog.java:6)
                </error>
                </testcase>
                <testcase classname="RunCucumberTest" name="Refuse a missing pet">
                <error message="Could not invoke step [no pet named {string}]">Caused by: %s</error>
                </testcase>
                </testsuite>
                """.formatted(cut));

        assertThat(reports.outcomes()).containsExactly(
                Map.of("test", "RunCucumberTest > Adopt an available pet", "outcome", "errored", "type",
                        "io.cucumber.core.exception.CucumberException", "message",
                        "Could not invoke step [a pet named {string}]", "cause",
                        "java.lang.UnsupportedOperationException: not implemented: PetCatalog"),
                Map.of("test", "RunCucumberTest > Refuse a missing pet", "outcome", "errored", "message",
                        "Could not invoke step [no pet named {string}]", "cause",
                        cut.substring(0, Reports.MESSAGE) + "..."));
        assertThat(reports.run().get("failureDetails")).as("the phase log keeps the message alone")
            .isEqualTo(List.of("RunCucumberTest > Adopt an available pet: Could not invoke step [a pet named {string}]",
                    "RunCucumberTest > Refuse a missing pet: Could not invoke step [no pet named {string}]"));
    }

    @Test
    void outcomesFailureDetailsAndMessagesAreCapped() {
        StringBuilder xml = new StringBuilder("<testsuites><testsuite>");
        for (int i = 0; i <= Reports.OUTCOMES; i++) {
            xml.append("<testcase name=\"t").append(i).append("\"><failure message=\"")
                .append("m".repeat(Reports.MESSAGE + 1)).append("\"/></testcase>");
        }
        Reports reports = new Reports();
        reports.add(xml.append("</testsuite></testsuites>").toString());

        assertThat(reports.tests()).isEqualTo(Reports.OUTCOMES + 1);
        assertThat(reports.failures()).isEqualTo(Reports.OUTCOMES + 1);
        assertThat(reports.outcomes()).hasSize(Reports.OUTCOMES);
        assertThat(reports.outcomes().getFirst()).containsEntry("message", "m".repeat(Reports.MESSAGE) + "...");
        assertThat(reports.run().get("failureDetails")).asInstanceOf(InstanceOfAssertFactories.LIST)
            .hasSize(Reports.DETAILS);
    }

    @Test
    void aFailureAfterAFullListOfPassesIsStillShownAheadOfThem() {
        StringBuilder xml = new StringBuilder("<testsuite>");
        for (int i = 0; i <= Reports.OUTCOMES; i++) {
            xml.append("<testcase name=\"p").append(i).append("\"/>");
        }
        Reports reports = new Reports();
        reports.add(xml.append("<testcase name=\"late\"><failure message=\"no\"/></testcase></testsuite>").toString());

        assertThat(reports.tests()).isEqualTo(Reports.OUTCOMES + 2);
        assertThat(reports.outcomes()).hasSize(Reports.OUTCOMES);
        assertThat(reports.outcomes().getFirst()).isEqualTo(Map.of("test", "late", "outcome", "failed", "message", "no"));
        assertThat(reports.outcomes().getLast()).containsEntry("test", "p" + (Reports.OUTCOMES - 2));
    }

    @Test
    void evidenceKeepsOccurrencesButDoesNotProveAPartiallySkippedOrFailingName() {
        Reports reports = new Reports();
        reports.add("""
                <testsuite>
                  <testcase name="passing"/>
                  <testcase name="passing"/>
                  <testcase name="skipped"/>
                  <testcase name="skipped"><skipped/></testcase>
                  <testcase name="failed"/>
                  <testcase name="failed"><failure/></testcase>
                  <testcase name="failed"><error/></testcase>
                </testsuite>
                """);

        assertThat(reports.failedTests()).containsExactly("failed", "failed");
        assertThat(reports.passedTests()).containsExactly("passing", "passing");
    }
}
