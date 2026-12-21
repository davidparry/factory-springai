package com.davidparry.factory.cucumber;

import java.time.Clock;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedCheckout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** Runs driven through the run driver, and single readiness steps, on scripted models. */
public class WorkflowSteps {

    private static final String READY = "{\"status\":\"READY\",\"confidence\":0.92,\"missing\":[],"
            + "\"criteriaChecklist\":[\"AC-1\"],\"rationale\":\"AC-1 is cited\"}";

    private static final String NEEDS_CLARIFICATION = "{\"status\":\"NEEDS_CLARIFICATION\",\"confidence\":0.8,"
            + "\"missing\":[\"currency\"],\"criteriaChecklist\":[],\"rationale\":\"the currency is not named\"}";

    private static final Producer FETCHER = Producer.source("requirements-fetcher");

    @Autowired
    private RunDriver driver;

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private PropositionRepository propositions;

    @Autowired
    private Clock clock;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    @Autowired
    private ScriptedCheckout checkout;

    private WorkId work;

    private RunResult result;

    private StepFailureException failure;

    private boolean designScripted;

    @Before
    public void clearModelScripts() {
        this.designScripted = false;
        this.judge.reset();
        this.design.reset();
    }

    private int judgeCallsBefore;

    private Map<String, Double> contextPlansBefore = Map.of();

    private Map<String, Double> attemptsBefore = Map.of();

    private Map<String, Double> statusesBefore = Map.of();

    @Given("work {string} has requirements {string}")
    public void workHasRequirements(String work, String requirements) {
        post(new WorkId(work), FETCHER, MemoryId.REQUIREMENTS, requirements);
    }

    @Given("work {string} has requirements of {int} words")
    public void workHasRequirementsOfWords(String work, int words) {
        post(new WorkId(work), FETCHER, MemoryId.REQUIREMENTS, "Must do X. AC-1: X happens." + " word".repeat(words));
    }

    @Given("work {string} has {int} long prior answers")
    public void workHasLongPriorAnswers(String work, int answers) {
        for (int i = 1; i <= answers; i++) {
            post(new WorkId(work), Producer.human(), MemoryId.PRIOR_QA,
                    "Q: question " + i + "? A: " + "answer words ".repeat(300));
        }
    }

    @Given("work {string} has the prior answer {string}")
    public void workHasThePriorAnswer(String work, String answer) {
        post(new WorkId(work), Producer.human(), MemoryId.PRIOR_QA, answer);
    }

    @Given("the memory selector is unsure which answers matter")
    public void theMemorySelectorIsUnsure() {
        this.judge.respondsWith("{\"ids\":[\"e2\"],\"confidence\":0.3,\"reason\":\"cannot tell\"}");
    }

    @Given("the judge answers {string}")
    public void theJudgeAnswers(String status) {
        this.judge.respondsWith(verdict(status));
        if ("READY".equals(status)) {
            this.judge.respondsWith(CATALOG);
        }
    }

    /** Before each of the judge's steps that has more memory than room, the selector is asked first. */
    @Given("the judge answers {string}, unsure at each step which answers matter")
    public void theJudgeAnswersUnsureWhichAnswersMatter(String status) {
        theMemorySelectorIsUnsure();
        this.judge.respondsWith(verdict(status));
        if ("READY".equals(status)) {
            theMemorySelectorIsUnsure();
            this.judge.respondsWith(CATALOG);
        }
    }

    @Given("the judge's provider is unavailable once, then the judge answers {string}")
    public void theJudgesProviderIsUnavailableOnce(String status) {
        this.judge.fails(new TransientAiException("503 - Service Unavailable")).respondsWith(verdict(status));
        if ("READY".equals(status)) {
            this.judge.respondsWith(CATALOG);
        }
    }

    @Given("the design model names the components {string}")
    public void theDesignModelNamesTheComponents(String names) {
        this.design.respondsWith(componentDraft(names));
        queueDesignFollowUps();
    }

    @Given("a READY verdict for {string} citing {string}")
    public void aReadyVerdictCiting(String work, String citation) {
        this.work = new WorkId(work);
        this.designScripted = false;
        post(this.work, FETCHER, MemoryId.REQUIREMENTS, "Must do X. " + citation + ": X happens.");
        this.judge.respondsWith(READY).respondsWith(CATALOG);
    }

    @Given("the design model will invent a task with no source requirement")
    public void theDesignModelInventsATask() {
        this.designScripted = true;
        this.design.respondsWith(componentDraft("Billing"));
        this.design.respondsWith(RISKS);
        String invented = "{\"tasks\":[{\"id\":\"t1\",\"requirementId\":\"MADE-UP\",\"summary\":\"invented\"}]}";
        this.design.respondsWith(invented);
        this.design.respondsWith(invented);
    }

    @When("the design branch runs")
    public void theDesignBranchRuns() {
        if (!this.designScripted) {
            this.design.respondsWith(componentDraft("Billing"));
            queueDesignFollowUps();
        }
        this.result = this.driver.run(RunRequest.of(this.work));
    }

    @Then("components are produced")
    public void componentsAreProduced() {
        assertThat(succeeded("requirements.catalog").result()).isEqualTo(StepAttempt.Result.SUCCEEDED);
        assertThat(succeeded("design.components").result()).isEqualTo(StepAttempt.Result.SUCCEEDED);
    }

    @Then("risks are produced")
    public void risksAreProduced() {
        assertThat(succeeded("design.risks").result()).isEqualTo(StepAttempt.Result.SUCCEEDED);
    }

    @Then("every task traces back to an acceptance criterion")
    public void everyTaskTraces() {
        assertThat(this.result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(succeeded("traceability").result()).isEqualTo(StepAttempt.Result.SUCCEEDED);
    }

    @Then("the task plan step fails traceability")
    public void theTaskPlanStepFailsTraceability() {
        assertThat(this.result.status()).isEqualTo(RunStatus.FAILED);
        assertThat(this.result.reason()).isEqualTo("traceability");
        assertThat(this.result.state().step()).isEqualTo(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1).value());
        assertThat(board(this.work).attempts()).as("traceability never runs on a plan its step refused")
                .noneMatch(recorded -> recorded.attempt().agent().equals(AgentId.TRACEABILITY.value()));
    }

    @Given("the run for work {string} has completed")
    public void theRunHasCompleted(String work) {
        run(RunRequest.of(new WorkId(work)));
        theRunIs("completed");
    }

    @Given("the run for work {string} was stopped by a restart while the design model was answering")
    public void theRunWasStoppedByARestart(String work) {
        this.design.crashes();
        assertThatThrownBy(() -> this.driver.run(RunRequest.of(new WorkId(work))))
                .isInstanceOf(ScriptedChatModel.ProcessCrash.class);
        assertThat(board(new WorkId(work)).state()).hasValueSatisfying(
                state -> assertThat(state.status()).as("the board still says the run is under way")
                        .isEqualTo(RunStatus.RUNNING));
    }

    @Given("a run for work {string} in product {string} completed after the answer {string}")
    public void aRunCompletedAfterTheAnswer(String work, String product, String answer) {
        WorkId id = new WorkId(work);
        RunRequest request = RunRequest.of(id, productContext(product));
        post(id, FETCHER, MemoryId.REQUIREMENTS, "Invoices are charged monthly. AC-1: an invoice is charged each month.");
        this.judge.respondsWith(NEEDS_CLARIFICATION);
        assertThat(this.driver.run(request).status()).isEqualTo(RunStatus.WAITING);

        post(id, Producer.human(), MemoryId.PRIOR_QA, answer);
        this.judge.respondsWith(READY).respondsWith(CATALOG);
        theDesignModelNamesTheComponents("Billing");
        assertThat(this.driver.run(request).status()).isEqualTo(RunStatus.COMPLETED);
    }

    @When("the readiness step runs for work {string}")
    public void theReadinessStepRuns(String work) {
        WorkId id = new WorkId(work);
        String requirements = board(id).requirements().orElseThrow();
        this.judgeCallsBefore = this.judge.callCount();
        this.contextPlansBefore = byStepAndOutcome(AppMeters.CONTEXT_TOKENS);
        try {
            this.catalog.require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                    .run(new RequirementsDocument(requirements), new AgentSession(id));
        }
        catch (StepFailureException refused) {
            this.failure = refused;
        }
    }

    @When("the run for work {string} starts")
    public void theRunStarts(String work) {
        run(RunRequest.of(new WorkId(work)));
    }

    @When("the run for work {string} is resumed")
    public void theRunIsResumed(String work) {
        run(RunRequest.of(new WorkId(work)));
    }

    @When("the run for work {string} in product {string} starts")
    public void theRunInProductStarts(String work, String product) {
        run(RunRequest.of(new WorkId(work), productContext(product)));
    }

    @Then("the run is {string}")
    public void theRunIs(String status) {
        assertThat(this.result.status().code()).as("reason: %s", this.result.reason()).isEqualTo(status);
    }

    @Then("the run is {string} for {string}")
    public void theRunIsFor(String status, String reason) {
        theRunIs(status);
        assertThat(this.result.reason()).isEqualTo(reason);
    }

    @Then("step {string} was attempted {int} time(s)")
    public void stepWasAttempted(String step, int attempts) {
        assertThat(board(this.work).attempts())
                .filteredOn(recorded -> recorded.attempt().agent().equals(step))
                .hasSize(attempts);
    }

    @Then("step {string} was answered by {string}")
    public void stepWasAnsweredBy(String step, String model) {
        assertThat(succeeded(step).model()).isEqualTo(model);
    }

    @Then("step {string} routed {string}")
    public void stepRouted(String step, String routing) {
        assertThat(succeeded(step).routing()).containsExactly(routing.split(", "));
    }

    @Then("step {string} cost {double} US dollars")
    public void stepCost(String step, double usd) {
        assertThat(succeeded(step).costUsd()).isCloseTo(usd, within(1e-9));
    }

    @Then("{int} attempt(s) at step {string} is/are counted with outcome {string}")
    public void attemptsAreCounted(int attempts, String step, String outcome) {
        assertThat(byStepAndOutcome(AppMeters.STEP_ATTEMPT).getOrDefault(step + "|" + outcome, 0.0)
                - this.attemptsBefore.getOrDefault(step + "|" + outcome, 0.0)).isEqualTo(attempts);
    }

    @Then("the judge was called {int} time(s)")
    public void theJudgeWasCalled(int calls) {
        assertThat(this.judge.callCount()).isEqualTo(calls);
    }

    @Then("the judge's prompt holds the newest answer but not the oldest")
    public void theJudgesPromptHoldsTheNewestAnswer() {
        assertThat(judgePrompt()).contains("Q: question 40?").doesNotContain("Q: question 1?");
    }

    @Then("the judge's prompt lists the omitted memory")
    public void theJudgesPromptListsTheOmittedMemory() {
        assertThat(judgePrompt()).contains("## Omitted memory");
    }

    @Then("the context tokens are recorded for step {string} with outcome {string}")
    public void theContextTokensAreRecorded(String step, String outcome) {
        assertThat(byStepAndOutcome(AppMeters.CONTEXT_TOKENS).getOrDefault(step + "|" + outcome, 0.0)
                - this.contextPlansBefore.getOrDefault(step + "|" + outcome, 0.0)).isEqualTo(1);
    }

    @Then("the step is refused for {string} without calling the model")
    public void theStepIsRefusedWithoutCallingTheModel(String reason) {
        assertThat(this.failure).as("the step was refused").isNotNull();
        assertThat(this.failure.failure().reason()).isEqualTo(reason);
        assertThat(this.judge.callCount()).isEqualTo(this.judgeCallsBefore);
    }

    @Then("the judge's prompt contains {string}")
    public void theJudgesPromptContains(String text) {
        assertThat(judgePrompt()).contains(text);
    }

    @Then("the judge's prompt contains {string} once")
    public void theJudgesPromptContainsOnce(String text) {
        assertThat(judgePrompt().split(Pattern.quote(text), -1)).as("the prompt splits once around it").hasSize(2);
    }

    @Then("the judge's prompt does not contain {string}")
    public void theJudgesPromptDoesNotContain(String text) {
        assertThat(judgePrompt()).doesNotContain(text);
    }

    @Then("product {string} remembers {string} as a pinned answer")
    public void productRemembersAsAPinnedAnswer(String product, String text) {
        assertThat(this.propositions.query(PropositionQuery.forContext(productContext(product)), this.clock.instant()))
                .filteredOn(proposition -> proposition.text().equals(text))
                .singleElement()
                .satisfies(answer -> {
                    assertThat(answer.type()).isEqualTo(KnowledgeType.PROCEDURAL);
                    assertThat(answer.pinned()).isTrue();
                });
    }

    @Then("no entry on the board of work {string} is hidden")
    public void noEntryOnTheBoardIsHidden(String work) {
        assertThat(this.memory.history(new WorkId(work))).isNotEmpty().noneMatch(MemoryEntry::hidden);
    }

    @Then("the board of work {string} still holds the prior answer {string}")
    public void theBoardStillHoldsThePriorAnswer(String work, String answer) {
        assertThat(this.memory.visible(new WorkId(work), MemoryId.PRIOR_QA)).extracting(MemoryEntry::payload)
                .anyMatch(payload -> payload.startsWith(answer));
    }

    @Then("the run status {string} is counted")
    public void theRunStatusIsCounted(String status) {
        assertThat(runStatuses().getOrDefault(status, 0.0) - this.statusesBefore.getOrDefault(status, 0.0))
                .isEqualTo(1);
    }

    private void run(RunRequest request) {
        this.work = request.work();
        this.attemptsBefore = byStepAndOutcome(AppMeters.STEP_ATTEMPT);
        this.statusesBefore = runStatuses();
        this.result = this.driver.run(request);
    }

    private Map<String, Double> runStatuses() {
        return this.registry.find(AppMeters.RUN_STATUS).counters().stream()
                .collect(Collectors.toMap(counter -> counter.getId().getTag("status"), Counter::count, Double::sum));
    }

    private RunBoard board(WorkId work) {
        return new RunBoard(this.memory, this.codec, work);
    }

    private StepAttempt succeeded(String step) {
        return board(this.work).attempts().stream()
                .map(RecordedAttempt::attempt)
                .filter(attempt -> attempt.agent().equals(step) && attempt.result() == StepAttempt.Result.SUCCEEDED)
                .reduce((earlier, later) -> later)
                .orElseThrow(() -> new AssertionError("step " + step + " has no successful attempt"));
    }

    /** The JSON a design model answers with when it names {@code names}, separated by commas. */
    static String componentDraft(String names) {
        String components = Arrays.stream(names.split(",")).map(name -> {
            String trimmed = name.strip();
            String id = trimmed.toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
            return "{\"id\":\"" + id + "\",\"name\":\"" + trimmed + "\",\"responsibility\":\"" + trimmed
                    + "\",\"requirementIds\":[\"AC-1\"]}";
        }).collect(Collectors.joining(","));
        return "{\"components\":[" + components + "],\"rationale\":\"named in the requirements\"}";
    }

    static final String RISKS = "{\"risks\":[\"AC-1 scope\"]}";

    static final String TASKS = "{\"tasks\":[{\"id\":\"t1\",\"requirementId\":\"AC-1\",\"summary\":\"do the work\"}]}";

    static final String TRACE = "{\"coveredRequirementIds\":[\"AC-1\"]}";

    static final String TECHNICAL = "{\"application\":{\"name\":\"ledger-widget\",\"language\":\"java\","
            + "\"build\":\"maven\",\"present\":\"a library\"},\"changes\":[{\"requirementId\":\"AC-1\","
            + "\"work\":\"Record the charge with the build already there.\"}],\"openDecisions\":[],"
            + "\"requirements\":[{\"title\":\"Record the charge\","
            + "\"story\":\"As a service, I want the charge recorded, so that the ledger matches.\","
            + "\"given\":\"a charge is accepted\",\"when\":\"it is stored\",\"then\":\"the charge is recorded\"}],"
            + "\"design\":\"Record the charge with the build already there.\"}";

    static final String CATALOG = "{\"criteria\":[{\"id\":\"AC-1\",\"text\":\"Given X is asked for, when it runs,"
            + " then X happens\"}],\"overlaps\":[]}";

    static final String DESIGN_APPROVED = "{\"verdict\":\"approved\",\"findings\":[]}";

    /**
     * The replies after the component draft. The design review asks its model only when the run wrote a
     * requirement in a checkout, so its approval is queued then.
     */
    private void queueDesignFollowUps() {
        this.design.respondsWith(RISKS);
        this.design.respondsWith(TASKS);
        this.judge.respondsWith(TRACE);
        if (this.checkout.wroteRequirements()) {
            this.design.respondsWith(DESIGN_APPROVED);
        }
        this.design.respondsWith(TECHNICAL);
    }

    /** Queues the design branch's replies now, then what {@code after} queues for the steps after the design. */
    void queueDesign(Runnable after) {
        this.designScripted = true;
        this.design.respondsWith(componentDraft("Billing"));
        queueDesignFollowUps();
        after.run();
    }

    /** Lets {@code replies} queue every reply of the design branch, its rounds included, in place of the run's. */
    void queueDesignRounds(Runnable replies) {
        this.designScripted = true;
        replies.run();
    }

    /** The work the scenario's run is for. */
    WorkId work() {
        return this.work;
    }

    private String judgePrompt() {
        return this.judge.lastPrompt().getUserMessage().getText();
    }

    private void post(WorkId work, Producer producer, MemoryId slice, String text) {
        String posted = slice == MemoryId.REQUIREMENTS && !text.contains("https://")
                ? text + "\n\nRepository: https://github.com/davidparry/petstore-factory" : text;
        this.memory.append(work, this.memory.head(work), producer, List.of(new NewEntry(slice, "String", posted)));
    }

    private static ContextId productContext(String product) {
        return new ContextId("product:" + product);
    }

    private static String verdict(String status) {
        return switch (status) {
            case "READY" -> READY;
            case "NEEDS_CLARIFICATION" -> NEEDS_CLARIFICATION;
            default -> throw new IllegalArgumentException("No scripted verdict for " + status);
        };
    }

    /** How often each meter of this name was recorded, keyed {@code step|outcome}, summed across other tags. */
    private Map<String, Double> byStepAndOutcome(String name) {
        Map<String, Double> counts = new HashMap<>();
        for (Meter meter : this.registry.find(name).meters()) {
            double count = switch (meter) {
                case Counter counter -> counter.count();
                case DistributionSummary summary -> summary.count();
                default -> 0;
            };
            counts.merge(meter.getId().getTag("step") + "|" + meter.getId().getTag("outcome"), count, Double::sum);
        }
        return counts;
    }
}
