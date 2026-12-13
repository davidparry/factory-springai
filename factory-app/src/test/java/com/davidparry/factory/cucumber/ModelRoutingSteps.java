package com.davidparry.factory.cucumber;

import java.time.Clock;
import java.util.Map;
import java.util.stream.Collectors;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.errors.UnexpectedStatusCodeException;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CostBudget;
import com.davidparry.factory.adapter.llm.SpendWindow;
import com.davidparry.factory.adapter.llm.TokenBudget;
import com.davidparry.factory.adapter.llm.TokenLedger;
import com.davidparry.factory.config.ModelsProperties;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Provider failures and spend that move a call between an agent's models, and the meters counting each move and its cost. */
public class ModelRoutingSteps {

    private static final JsonValue NO_BODY = JsonValue.from(Map.of());

    /** Spends by no agent a scenario runs, so they count against a model's budgets and no agent's. */
    private static final AgentId ANOTHER_AGENT = new AgentId("another-agent");

    @Autowired
    private CucumberSpringConfiguration.RouterMemory router;

    @Autowired
    private TokenLedger ledger;

    @Autowired
    private ModelsProperties models;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private Clock clock;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel anthropic;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel ollama;

    private Map<String, Double> routesBefore = Map.of();

    private Map<String, Double> costsBefore = Map.of();

    private Map<String, Double> tokensBefore = Map.of();

    @Before
    public void startWithNothingLearned() {
        this.router.forget();
        this.routesBefore = routes();
        this.costsBefore = costs();
        this.tokensBefore = tokens();
    }

    @Given("Anthropic is overloaded")
    public void anthropicIsOverloaded() {
        this.anthropic.fails(new UnexpectedStatusCodeException.Builder().statusCode(529)
                .headers(Headers.builder().build())
                .body(NO_BODY)
                .build());
    }

    @Given("Anthropic rejects the API key")
    public void anthropicRejectsTheApiKey() {
        this.anthropic.fails(new UnauthorizedException.Builder().headers(Headers.builder().build()).body(NO_BODY).build());
    }

    @Given("model {string} has spent its token budget for this minute")
    public void modelHasSpentItsTokenBudget(String model) {
        TokenBudget budget = this.models.tokenBudgets().get(model);
        assertThat(budget).as("factory.models.token-budgets.[%s]", model).isNotNull();
        this.ledger.record(ANOTHER_AGENT, model, budget.perMinute(), 0, this.clock.instant());
    }

    @Given("model {string} has spent its dollar budget for today")
    public void modelHasSpentItsDollarBudget(String model) {
        CostBudget budget = this.models.costBudgets().get(model);
        assertThat(budget).as("factory.models.cost-budgets.[%s]", model).isNotNull();
        this.ledger.record(ANOTHER_AGENT, model, 0, budget.limitMicros(SpendWindow.DAY), this.clock.instant());
    }

    @Given("agent {string} has spent its dollar budget on model {string} for today")
    public void agentHasSpentItsDollarBudget(String agent, String model) {
        AgentCostBudget budget = this.models.agentCostBudgets().getOrDefault(agent, Map.of()).get(model);
        assertThat(budget).as("factory.models.agent-cost-budgets.[%s].[%s]", agent, model).isNotNull();
        this.ledger.record(new AgentId(agent), model, 0, budget.limitMicros(SpendWindow.DAY), this.clock.instant());
    }

    @Given("the design model reads board entry {int} using {int} prompt and {int} completion tokens")
    public void theDesignModelReadsBoardEntry(int sequence, int promptTokens, int completionTokens) {
        this.anthropic.respondsWithToolCall("boardGet", "{\"sequence\":%d}".formatted(sequence), promptTokens,
                completionTokens);
    }

    @Given("the design model names the components {string} using {int} prompt and {int} completion tokens")
    public void theDesignModelNamesTheComponentsUsing(String names, int promptTokens, int completionTokens) {
        this.anthropic.respondsWithUsage(WorkflowSteps.componentDraft(names), promptTokens, completionTokens);
        this.anthropic.respondsWithUsage(WorkflowSteps.RISKS, 0, 0);
        this.anthropic.respondsWithUsage(WorkflowSteps.TASKS, 0, 0);
        this.ollama.respondsWith(WorkflowSteps.TRACE);
        this.anthropic.respondsWithUsage(WorkflowSteps.TECHNICAL, 0, 0);
    }

    @Given("the design model names the components {string} using {int} prompt and {int} completion tokens, {int} read from the cache and {int} written to it")
    public void theDesignModelNamesTheComponentsUsingTheCache(String names, int promptTokens, int completionTokens,
            int cacheRead, int cacheWrite) {
        this.anthropic.respondsWithUsage(WorkflowSteps.componentDraft(names), promptTokens, completionTokens, cacheRead,
                cacheWrite);
        this.anthropic.respondsWithUsage(WorkflowSteps.RISKS, 0, 0);
        this.anthropic.respondsWithUsage(WorkflowSteps.TASKS, 0, 0);
        this.ollama.respondsWith(WorkflowSteps.TRACE);
        this.anthropic.respondsWithUsage(WorkflowSteps.TECHNICAL, 0, 0);
    }

    @Given("the local design fallback names the components {string}")
    public void theLocalDesignFallbackNamesTheComponents(String names) {
        this.ollama.respondsWith(WorkflowSteps.componentDraft(names));
        this.ollama.respondsWith(WorkflowSteps.RISKS);
        this.ollama.respondsWith(WorkflowSteps.TASKS);
        this.ollama.respondsWith(WorkflowSteps.TRACE);
        this.ollama.respondsWith(WorkflowSteps.TECHNICAL);
        this.anthropic.respondsWith(WorkflowSteps.RISKS);
        this.anthropic.respondsWith(WorkflowSteps.TASKS);
        this.anthropic.respondsWith(WorkflowSteps.TECHNICAL);
    }

    @Given("the judge's provider is unavailable {int} times")
    public void theJudgesProviderIsUnavailable(int times) {
        for (int i = 0; i < times; i++) {
            this.ollama.fails(new TransientAiException("503 - Service Unavailable"));
        }
    }

    @Then("Anthropic was not called")
    public void anthropicWasNotCalled() {
        assertThat(this.anthropic.callCount()).isZero();
    }

    @Then("Anthropic was called {int} time(s)")
    public void anthropicWasCalled(int calls) {
        assertThat(this.anthropic.callCount()).isEqualTo(calls);
    }

    @Then("model {string} is counted {int} time(s) at step {string} with outcome {string}")
    public void modelIsCounted(String model, int times, String step, String outcome) {
        String key = step + "|" + model + "|" + outcome;
        assertThat(routes().getOrDefault(key, 0.0) - this.routesBefore.getOrDefault(key, 0.0)).isEqualTo(times);
    }

    @Then("model {string} is counted {double} US dollars at step {string}")
    public void modelIsCountedDollars(String model, double usd, String step) {
        String key = step + "|" + model;
        assertThat(costs().getOrDefault(key, 0.0) - this.costsBefore.getOrDefault(key, 0.0))
                .isCloseTo(usd, within(1e-9));
    }

    @Then("model {string} is counted {int} {word} tokens at step {string}")
    public void modelIsCountedTokens(String model, int tokens, String type, String step) {
        String key = step + "|" + model + "|" + type;
        assertThat(tokens().getOrDefault(key, 0.0) - this.tokensBefore.getOrDefault(key, 0.0)).isEqualTo(tokens);
    }

    /** How often each model was routed, keyed {@code step|model|outcome}. */
    private Map<String, Double> routes() {
        return this.registry.find(AppMeters.MODEL_ROUTE).counters().stream().collect(Collectors.toMap(
                counter -> counter.getId().getTag("step") + "|" + counter.getId().getTag("model") + "|"
                        + counter.getId().getTag("outcome"),
                Counter::count, Double::sum));
    }

    /** US dollars counted for each model, keyed {@code step|model}. */
    private Map<String, Double> costs() {
        return this.registry.find(AppMeters.MODEL_COST).counters().stream().collect(Collectors.toMap(
                counter -> counter.getId().getTag("step") + "|" + counter.getId().getTag("model"),
                Counter::count, Double::sum));
    }

    /** Tokens counted for each model, keyed {@code step|model|type}. */
    private Map<String, Double> tokens() {
        return this.registry.find(AppMeters.MODEL_TOKENS).counters().stream().collect(Collectors.toMap(
                counter -> counter.getId().getTag("step") + "|" + counter.getId().getTag("model") + "|"
                        + counter.getId().getTag("type"),
                Counter::count, Double::sum));
    }
}
