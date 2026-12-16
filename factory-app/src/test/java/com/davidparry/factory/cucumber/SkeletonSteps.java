package com.davidparry.factory.cucumber;

import java.util.List;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.davidparry.factory.testsupport.HttpProbe;

import static org.assertj.core.api.Assertions.assertThat;

public class SkeletonSteps {

    @LocalServerPort
    private int port;

    private String before;

    private String scrape;

    /** Up, and scraped once, so a scenario can tell its own meters from those earlier scenarios left. */
    @Given("the factory application is running on the local profile")
    public void theApplicationIsRunning() {
        HttpProbe probe = HttpProbe.onLocalPort(this.port);
        assertThat(probe.health()).contains("\"status\":\"UP\"");
        this.before = probe.prometheusScrape();
    }

    @When("the metrics endpoint is scraped")
    public void theMetricsEndpointIsScraped() {
        this.scrape = HttpProbe.onLocalPort(this.port).prometheusScrape();
    }

    @Then("the scrape contains {string}")
    public void theScrapeContains(String expected) {
        assertThat(this.scrape).isNotNull().contains(expected);
    }

    /** The scraped series of {@code app.ai.guardrail.violation} for {@code rule}, tags and all. */
    @Then("the guardrail line for rule {string} contains {string}")
    public void theGuardrailLineContains(String rule, String expected) {
        assertThat(guardrailLines(scrape(), rule))
            .as("the scrape holds a guardrail series for rule %s", rule)
            .isNotEmpty()
            .allSatisfy(line -> assertThat(line).contains(expected));
    }

    /** How far the scenario moved the guardrail series for {@code rule} since it found the application up. */
    @Then("the guardrail count for rule {string} rose by {int}")
    public void theGuardrailCountRose(String rule, int by) {
        assertThat(this.before).as("the scenario found the application running").isNotNull();
        assertThat(guardrailCount(scrape(), rule) - guardrailCount(this.before, rule)).isEqualTo(by);
    }

    private static List<String> guardrailLines(String scrape, String rule) {
        return scrape.lines()
            .filter(line -> line.startsWith("app_ai_guardrail_violation_total{") && line.contains("rule=\"" + rule + "\""))
            .toList();
    }

    private static double guardrailCount(String scrape, String rule) {
        double count = 0;
        for (String line : guardrailLines(scrape, rule)) {
            count += Double.parseDouble(line.substring(line.lastIndexOf("} ") + 2).split(" ")[0]);
        }
        return count;
    }

    /** What the last scrape in this scenario returned. */
    String scrape() {
        assertThat(this.scrape).as("the scenario scraped the metrics endpoint").isNotNull();
        return this.scrape;
    }
}
