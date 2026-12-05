package com.davidparry.factory.cucumber;

import java.util.Map;
import java.util.stream.Collectors;

import io.cucumber.java.Before;
import io.cucumber.java.en.Then;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;

import com.davidparry.factory.observability.AppMeters;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The meters a run's verdicts and waits move. Every scenario shares the application and its
 * registry, so each meter is read against its value when the scenario started.
 */
public class ObservabilitySteps {

    @Autowired
    private MeterRegistry registry;

    private Map<String, Double> verdictsBefore;

    private double roundsBefore;

    private double pendingBefore;

    @Before
    public void readTheMetersAtTheStart() {
        this.verdictsBefore = verdicts();
        this.roundsBefore = rounds();
        this.pendingBefore = pending();
    }

    @Then("the verdict counter for status {string} increased by {int}")
    public void theVerdictCounterIncreasedBy(String status, int by) {
        assertThat(verdicts().getOrDefault(status, 0.0) - this.verdictsBefore.getOrDefault(status, 0.0))
                .isEqualTo(by);
    }

    @Then("the clarification round counter increased by {int}")
    public void theClarificationRoundCounterIncreasedBy(int by) {
        assertThat(rounds() - this.roundsBefore).isEqualTo(by);
    }

    @Then("the pending evaluation gauge is {int}")
    public void thePendingEvaluationGaugeIs(int works) {
        assertThat(pending() - this.pendingBefore).as("works this scenario left waiting for answers")
                .isEqualTo(works);
    }

    private Map<String, Double> verdicts() {
        return this.registry.find(AppMeters.VERDICT).counters().stream()
                .collect(Collectors.toMap(counter -> counter.getId().getTag("status"), Counter::count, Double::sum));
    }

    private double rounds() {
        return this.registry.find(AppMeters.CLARIFICATION_ROUND).counters().stream()
                .mapToDouble(Counter::count).sum();
    }

    private double pending() {
        return this.registry.get(AppMeters.REQUIREMENTS_PENDING_EVALUATION).gauge().value();
    }
}
