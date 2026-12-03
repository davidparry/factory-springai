package com.davidparry.factory.cucumber;

import java.util.Map;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import com.davidparry.factory.adapter.llm.ModelCooldowns;
import com.davidparry.factory.adapter.llm.SpendLedger;
import com.davidparry.factory.adapter.llm.SpendWindow;
import com.davidparry.factory.config.ModelsProperties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Claude failing, budgets spent before a run starts, the cooldowns the role resolver reads, and
 * what Embabel priced each step's calls at.
 */
public class ModelRoutingSteps {

    private static final JsonValue NO_BODY = JsonValue.from(Map.of());

    @Autowired
    private WorkflowSteps workflow;

    @Autowired
    private SpendLedger spend;

    @Autowired
    private ModelsProperties models;

    @Autowired
    private ModelCooldowns cooldowns;

    @Autowired
    private StepSpend steps;

    @Given("Anthropic is overloaded")
    public void anthropicIsOverloaded() {
        this.workflow.design().fails(new UnexpectedStatusCodeException.Builder().statusCode(529)
                .headers(Headers.builder().build())
                .body(NO_BODY)
                .build());
    }

    @Given("Anthropic rejects the API key")
    public void anthropicRejectsTheApiKey() {
        this.workflow.design()
                .fails(new UnauthorizedException.Builder().headers(Headers.builder().build()).body(NO_BODY).build());
    }

    @Given("model {string} has spent its token budget for this minute")
    public void modelHasSpentItsTokenBudget(String model) {
        Long limit = this.models.tokenBudgets().get(model).limit(SpendWindow.MINUTE);
        this.spend.record(null, model, limit, 0);
    }

    @Given("model {string} has spent its dollar budget for today")
    public void modelHasSpentItsDollarBudget(String model) {
        Long limit = this.models.costBudgets().get(model).limitMicros(SpendWindow.DAY);
        this.spend.record(null, model, 0, limit);
    }

    @Given("agent {string} has spent its dollar budget on model {string} for today")
    public void agentHasSpentItsDollarBudget(String agent, String model) {
        Long limit = this.models.agentCostBudgets().get(agent).get(model).limitMicros(SpendWindow.DAY);
        this.spend.record(agent, model, 0, limit);
    }

    @Given("agent {string} has spent {double} US dollars on model {string} today")
    public void agentHasSpentDollars(String agent, double dollars, String model) {
        this.spend.record(agent, model, 0, Math.round(dollars * 1_000_000));
    }

    @Then("model {string} is cooling down")
    public void modelIsCoolingDown(String model) {
        assertThat(this.cooldowns.cooling(model)).isTrue();
    }

    @Then("step {string} cost {double} US dollars")
    public void stepCost(String step, double dollars) {
        assertThat(this.steps.of(this.workflow.work().value(), step)).isCloseTo(dollars, within(1e-9));
    }

    @Then("step {string} of work {string} cost {double} US dollars")
    public void stepOfWorkCost(String step, String work, double dollars) {
        assertThat(this.steps.of(work, step)).isCloseTo(dollars, within(1e-9));
    }

    @Then("Embabel counts {double} US dollars for the run")
    public void embabelCountsDollars(double dollars) {
        assertThat(this.workflow.counted("embabel.llm.cost.total")).isCloseTo(dollars, within(1e-9));
    }
}
