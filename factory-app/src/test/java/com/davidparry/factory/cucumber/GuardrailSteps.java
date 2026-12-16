package com.davidparry.factory.cucumber;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.davidparry.factory.adapter.agent.PackAgentFactory;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptListener;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepHistory;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.agent.ToolContract;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;

/** The readiness judge under the guardrails every call shares, plus the meters scenarios check. */
public class GuardrailSteps {

    private static final String REQUIREMENTS = "Must charge in EUR. AC-1: the charge is in EUR.";

    private static final String NOT_THE_SCHEMA = "{\"status\":\"READY\",\"confidence\":\"high\"}";

    private static final WorkId TOOL_WORK = new WorkId("GRD-tool-minimum");

    private static final WorkId CAPPED_WORK = new WorkId("GRD-tool-max");

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private PackAgentFactory agents;

    @Autowired
    private StepRunner steps;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    @Autowired
    private SearchRequirementsTool searchTool;

    private final Map<String, Double> violationsBefore = new HashMap<>();

    private final Map<List<String>, Double> stepViolationsBefore = new HashMap<>();

    private double schemaRetriesBefore;

    private long budget;

    private long spent;

    private StepFailureException failure;

    private ToolId requiredTool;

    private int requiredCalls;

    private Agent<String, String> contracted;

    private WorkId contractedWork;

    private int searchesBefore;

    private StepOutcome<String> outcome;

    private String requirements = "";

    @Before
    public void startFromACleanScript() {
        this.judge.reset();
        this.design.reset();
        this.registry.find(AppMeters.GUARDRAIL_VIOLATION).counters().forEach(counter -> {
            String rule = counter.getId().getTag("rule");
            this.violationsBefore.merge(rule, counter.count(), Double::sum);
            this.stepViolationsBefore.merge(List.of(rule, counter.getId().getTag("step")), counter.count(),
                    Double::sum);
        });
        this.schemaRetriesBefore = schemaRetries(AgentId.READINESS.value());
    }

    @Given("the requirements of work {string} say:")
    public void theRequirementsOfWorkSay(String work, String requirements) {
        WorkId id = new WorkId(work);
        this.memory.append(id, this.memory.head(id), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", requirements)));
        this.requirements = requirements;
    }

    @Given("the decision model answers:")
    public void theDecisionModelAnswers(String reply) {
        this.judge.respondsWith(reply);
    }

    @Given("the design model answers:")
    public void theDesignModelAnswers(String reply) {
        this.design.respondsWith(reply);
    }

    /** One call of the step's agent, guard included, on the work's board; a refusal is kept. */
    @When("the {string} step runs on work {string}")
    public void theStepRunsOnWork(String agent, String work) {
        AgentSession session = new AgentSession(new WorkId(work));
        try {
            switch (agent) {
                case "readiness" -> this.catalog.require(AgentId.READINESS, RequirementsDocument.class,
                        ReadinessVerdict.class).run(new RequirementsDocument(this.requirements), session);
                case "requirements.catalog" -> this.catalog.require(AgentId.REQUIREMENTS_CATALOG,
                        RequirementsDocument.class, CatalogDraft.class)
                        .run(new RequirementsDocument(this.requirements), session);
                case "design.risks" -> this.catalog.require(AgentId.DESIGN_RISKS, RequirementsDocument.class,
                        RiskList.class).run(new RequirementsDocument(this.requirements), session);
                case "architecture.survey" -> this.catalog.require(AgentId.ARCHITECTURE_SURVEY,
                        ArchitectureSurvey.class, ArchitectureBrief.class)
                        .run(new ArchitectureSurvey("Areas:\n- billing"), session);
                default -> throw new IllegalArgumentException("No guarded step " + agent);
            }
        }
        catch (StepFailureException refused) {
            this.failure = refused;
        }
    }

    @Then("the step's answer is refused with {string}")
    public void theStepsAnswerIsRefusedWith(String detail) {
        assertThat(this.failure).as("the guard refused the answer").isNotNull();
        assertThat(this.failure.failure().reason()).isEqualTo("schema-invalid");
        assertThat(this.failure.failure().detail()).contains(detail);
    }

    @Given("the session token budget is {int} tokens")
    public void theSessionTokenBudgetIs(int tokens) {
        this.budget = tokens;
    }

    @Given("the model has already spent {int} tokens")
    public void theModelHasAlreadySpent(int tokens) {
        this.spent = tokens;
    }

    @When("a step that needs {int} tokens runs")
    public void aStepThatNeedsTokensRuns(int tokens) {
        String requirements = REQUIREMENTS + " Detail" + " word".repeat(tokens);
        runReadiness(requirements, new AgentSession(new WorkId("GRD-budget"),
                RunBudget.of(this.budget).spend(this.spent)));
    }

    @Then("the step is refused")
    public void theStepIsRefused() {
        assertThat(this.failure).as("the step was refused").isNotNull();
        assertThat(this.failure.failure().reason()).isEqualTo("token-budget");
        assertThat(this.judge.callCount()).as("nothing was sent").isZero();
    }

    @Given("the model returns output that does not match the schema")
    public void theModelReturnsOutputThatDoesNotMatchTheSchema() {
        for (int i = 0; i < 6; i++) {
            this.judge.respondsWith(NOT_THE_SCHEMA);
        }
    }

    /** The decision step, given the tool and a contract on it, reading requirements from its own work. */
    @Given("the decision step requires at least {int} call(s) to the {string} tool")
    public void theDecisionStepRequiresCalls(int calls, String tool) {
        this.requiredTool = new ToolId(tool);
        this.requiredCalls = calls;
        this.memory.append(TOOL_WORK, this.memory.head(TOOL_WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", REQUIREMENTS)));
        AgentSpec<String, String> spec = AgentSpec.of(AgentId.READINESS, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("Judge the requirements. Read them with the " + tool + " tool before you answer.")
                .tools(this.requiredTool)
                .readMemories(MemoryId.REQUIREMENTS)
                .toolContract(new ToolContract(Map.of(this.requiredTool, calls)))
                .userMessage(input -> input)
                .build();
        this.contracted = this.agents.create(spec, MemorySelector.none());
        this.contractedWork = TOOL_WORK;
    }

    /** The decision step, given the scenario's search tool and a cap on its calls. */
    @Given("the decision step allows at most {int} calls to {string}")
    public void theDecisionStepAllowsAtMost(int calls, String tool) {
        ToolId capped = new ToolId(tool);
        AgentSpec<String, String> spec = AgentSpec.of(AgentId.READINESS, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("Judge the requirements. Search them with the " + tool + " tool before you answer.")
                .tools(capped)
                .toolContract(new ToolContract(Map.of(), Map.of(capped, calls)))
                .userMessage(input -> input)
                .build();
        this.contracted = this.agents.create(spec, MemorySelector.none());
        this.contractedWork = CAPPED_WORK;
        this.searchesBefore = this.searchTool.calls();
    }

    @Given("the model calls {string} {int} times")
    public void theModelCallsTimes(String tool, int times) {
        for (int call = 1; call <= times; call++) {
            this.judge.respondsWithToolCall(tool, "{\"phrase\":\"charge " + call + "\"}");
        }
        this.judge.respondsWith("READY");
    }

    @Given("the model answers without calling any tool until it is reminded")
    public void theModelAnswersWithoutCallingAnyToolUntilReminded() {
        this.judge.respondsWith("READY")
                .respondsWithToolCall("boardLast", "{\"slice\":\"requirements\"}")
                .respondsWith("READY");
    }

    /** A step with a tool contract runs with its retries; otherwise the readiness agent runs once. */
    @When("the step runs")
    public void theStepRuns() {
        if (this.contracted != null) {
            this.outcome = this.steps.run(StepKey.of(AgentId.READINESS, 1), StepHistory.empty(),
                    attempt -> this.contracted.run("Judge the requirements.",
                            new AgentSession(this.contractedWork).withAttempt(attempt)),
                    AttemptListener.none());
            return;
        }
        runReadiness(REQUIREMENTS, new AgentSession(new WorkId("GRD-schema")));
    }

    @Then("the model is nudged once to call the required tool")
    public void theModelIsNudgedOnce() {
        assertThat(this.outcome).isInstanceOf(StepOutcome.Succeeded.class);
        assertThat(this.outcome.attempts()).as("one refusal, then the reminded attempt").isEqualTo(2);
        List<Prompt> prompts = this.judge.recordedPrompts();
        String shortfall = "skipped required tools (" + this.requiredTool.value() + " 0/" + this.requiredCalls + ")";
        assertThat(prompts.getFirst().getUserMessage().getText()).doesNotContain("skipped required tools");
        assertThat(prompts.get(1).getUserMessage().getText()).contains(shortfall);
    }

    @Then("the third call returns an error response instead of throwing")
    public void theThirdCallReturnsAnErrorResponse() {
        assertThat(this.outcome).as("the step answered").isInstanceOf(StepOutcome.Succeeded.class);
        assertThat(this.outcome.attempts()).isEqualTo(1);
        assertThat(this.searchTool.calls() - this.searchesBefore).as("the tool ran up to its cap").isEqualTo(2);
        List<String> results = this.judge.lastPrompt().getInstructions().stream()
                .filter(ToolResponseMessage.class::isInstance)
                .flatMap(message -> ((ToolResponseMessage) message).getResponses().stream())
                .map(ToolResponseMessage.ToolResponse::responseData)
                .toList();
        assertThat(results).hasSize(3);
        assertThat(results.subList(0, 2)).allSatisfy(result -> assertThat(result).contains("AC-1"));
        assertThat(results.get(2)).isEqualTo("tool-max: searchRequirements may run at most 2 times in this call, "
                + "and it has. Answer with what it returned.");
    }

    @Then("the model is retried at most {int} times")
    public void theModelIsRetriedAtMost(int retries) {
        assertThat(this.failure).as("the step failed once retries ran out").isNotNull();
        assertThat(this.failure.failure().reason()).isEqualTo("schema-invalid");
        assertThat(this.judge.callCount() - 1).as("it stops at the cap").isEqualTo(retries);
        assertThat(this.judge.isScriptExhausted()).as("invalid answers were left unasked").isFalse();
    }

    @Then("the schema error is fed back to the model each time")
    public void theSchemaErrorIsFedBackEachTime() {
        List<Prompt> prompts = this.judge.recordedPrompts();
        assertThat(prompts.getFirst().getUserMessage().getText()).doesNotContain("Output JSON validation failed");
        assertThat(prompts.subList(1, prompts.size())).allSatisfy(prompt -> assertThat(
                prompt.getUserMessage().getText()).contains("Output JSON validation failed"));
    }

    @Then("a guardrail violation is counted for rule {string}")
    public void aGuardrailViolationIsCountedForRule(String rule) {
        double now = this.registry.find(AppMeters.GUARDRAIL_VIOLATION).tag("rule", rule).counters().stream()
                .mapToDouble(Counter::count)
                .sum();
        assertThat(now - this.violationsBefore.getOrDefault(rule, 0.0)).isEqualTo(1.0);
    }

    @Then("a guardrail violation is counted for rule {string} on step {string}")
    public void aGuardrailViolationIsCountedForRuleOnStep(String rule, String step) {
        violationsAreCountedForRuleOnStep(1, rule, step);
    }

    @Then("{int} guardrail violations are counted for rule {string} on step {string}")
    public void violationsAreCountedForRuleOnStep(int violations, String rule, String step) {
        double now = this.registry.find(AppMeters.GUARDRAIL_VIOLATION).tags("rule", rule, "step", step).counters()
                .stream()
                .mapToDouble(Counter::count)
                .sum();
        assertThat(now - this.stepViolationsBefore.getOrDefault(List.of(rule, step), 0.0)).isEqualTo(violations);
    }

    @Then("{int} schema retries are counted for step {string}")
    public void schemaRetriesAreCounted(int retries, String step) {
        assertThat(schemaRetries(step) - this.schemaRetriesBefore).isEqualTo(retries);
    }

    private void runReadiness(String requirements, AgentSession session) {
        Agent<RequirementsDocument, ReadinessVerdict> readiness = this.catalog.require(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        try {
            readiness.run(new RequirementsDocument(requirements), session);
        }
        catch (StepFailureException refused) {
            this.failure = refused;
        }
    }

    private double schemaRetries(String step) {
        Counter counter = this.registry.find(AppMeters.SCHEMA_RETRY).tag("step", step).counter();
        return counter == null ? 0 : counter.count();
    }
}
