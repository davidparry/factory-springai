package com.davidparry.factory.cucumber;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.HttpProbe;

import static org.assertj.core.api.Assertions.assertThat;

public class SkeletonSteps {

    @LocalServerPort
    private int port;

    @Autowired
    private MeterRegistry registry;

    private String scrape;

    @Given("the factory application is running on the local profile")
    public void theApplicationIsRunning() {
        assertThat(HttpProbe.onLocalPort(this.port).health()).contains("\"status\":\"UP\"");
    }

    @When("a guardrail violation is recorded for step {string} and rule {string}")
    public void aGuardrailViolationIsRecorded(String step, String rule) {
        Counter.builder(AppMeters.GUARDRAIL_VIOLATION)
                .tags(AppMeters.guardrailTags(rule, step, null, AppMeters.REFUSED))
                .register(this.registry)
                .increment();
    }

    @When("the metrics endpoint is scraped")
    public void theMetricsEndpointIsScraped() {
        this.scrape = HttpProbe.onLocalPort(this.port).prometheusScrape();
    }

    @Then("the scrape contains {string}")
    public void theScrapeContains(String expected) {
        assertThat(this.scrape).isNotNull().contains(expected);
    }

    /** What the last scrape in this scenario returned. */
    String scrape() {
        assertThat(this.scrape).as("the scenario scraped the metrics endpoint").isNotNull();
        return this.scrape;
    }
}
