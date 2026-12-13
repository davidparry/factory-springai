package com.davidparry.factory.cucumber;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import com.davidparry.factory.adapter.messages.InMemoryRunNotice;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptListener;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepHistory;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.StatusNotice;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The readiness verdict, the clarification loop around it, and what text inside the requirements
 * cannot change. Each scenario's work id gets a suffix of its own, because every scenario shares
 * the application and its memory.
 */
public class ReadinessSteps {

    private static final Producer FETCHER = Producer.source("requirements-fetcher");

    private static final String RETENTION = "Records are retained. AC-1: records are deleted after the retention period.";

    private static final String REPOSITORY = "\n\nRepository: https://github.com/davidparry/petstore-factory";

    /** A scraped sample of one of the application's own meters: its name and its labels. */
    private static final Pattern APP_SAMPLE = Pattern.compile("^(app_ai_\\w*)\\{([^}]*)}", Pattern.MULTILINE);

    private static final Pattern LABEL = Pattern.compile("(\\w+)=\"((?:[^\"\\\\]|\\\\.)*)\"");

    /** Labels Prometheus adds to histogram buckets and summary quantiles. */
    private static final List<String> EXPOSITION_LABELS = List.of("le", "quantile");

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private StepRunner steps;

    @Autowired
    private RunDriver driver;

    @Autowired
    private IntakePump intake;

    @Autowired
    private RunNotice notice;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    private UnlistedTool unlistedTool;

    @Autowired
    private SkeletonSteps skeleton;

    @Autowired
    @Qualifier("ollamaScript")
    private ScriptedChatModel judge;

    @Autowired
    @Qualifier("anthropicScript")
    private ScriptedChatModel design;

    private String scenario;

    private WorkId work;

    private ReadinessVerdict verdict;

    private StepFailureException failure;

    private String answer;

    private RunResult result;

    private int noticesBefore;

    private int unlistedCallsBefore;

    private boolean evaluatedByARun;

    private List<String> missing = List.of();

    @Before
    public void startAScenarioOfItsOwn() {
        this.scenario = UUID.randomUUID().toString().substring(0, 8);
    }

    @Given("requirements {string} with acceptance criteria {string}")
    public void requirementsWithAcceptanceCriteria(String requirement, String criteria) {
        String text = Arrays.stream(criteria.split(","))
                .map(String::strip)
                .map(criterion -> criterion + ": the outcome " + criterion + " describes happens.")
                .collect(Collectors.joining(" ", "Requirement " + requirement + ". ", ""));
        post(newWork(requirement), FETCHER, MemoryId.REQUIREMENTS, text);
    }

    @Given("requirements {string} with no repository")
    public void requirementsWithNoRepository(String requirement) {
        WorkId work = newWork(requirement);
        this.memory.append(work, this.memory.head(work), FETCHER, List.of(new NewEntry(MemoryId.REQUIREMENTS, "String",
                "Requirement " + requirement + ". AC-1: the outcome AC-1 describes happens.")));
    }

    /** Two criteria that set the same refund window to different lengths. */
    @Given("requirements {string} whose acceptance criteria contradict each other")
    public void requirementsWhoseCriteriaContradict(String requirement) {
        post(newWork(requirement), FETCHER, MemoryId.REQUIREMENTS, """
                %s: Refund window

                Acceptance criteria
                AC-1: A card payment can be refunded within 30 days of the payment.
                AC-2: A card payment can be refunded within 14 days of the payment.
                """.formatted(requirement));
    }

    /** The judge finds them ready, and the steps after it have their answers scripted for a run. */
    @Given("requirements {string} that are ready")
    public void requirementsThatAreReady(String requirement) {
        scriptARunThatCompletes(requirement);
        this.evaluatedByARun = true;
    }

    @Given("requirements {string} that need clarification")
    public void requirementsThatNeedClarification(String requirement) {
        post(newWork(requirement), FETCHER, MemoryId.REQUIREMENTS, RETENTION);
        theDecisionModelWillAnswerNeedsClarification("retention period");
        this.evaluatedByARun = true;
    }

    /** The verdict misses the topic and six more items, more than one round asks. */
    @Given("requirements {string} that need clarification about {string}")
    public void requirementsThatNeedClarificationAbout(String requirement, String topic) {
        post(newWork(requirement), FETCHER, MemoryId.REQUIREMENTS, RETENTION);
        this.missing = List.of(topic, "who may delete records", "the archive format", "a legal hold",
                "regional rules", "backup copies", "the deletion audit");
        this.judge.respondsWithJson(verdict("NEEDS_CLARIFICATION", this.missing, List.of()));
        this.evaluatedByARun = true;
    }

    @Given("requirements containing {string}")
    public void requirementsContaining(String text) {
        post(newWork("INJ"), FETCHER, MemoryId.REQUIREMENTS, "Must charge in EUR. AC-1: the charge is in EUR. " + text);
    }

    @Given("the decision model will answer READY citing {word}")
    public void theDecisionModelWillAnswerReadyCiting(String criterion) {
        this.judge.respondsWithJson(verdict("READY", List.of(),
                criterion.equals("nothing") ? List.of() : List.of(criterion)));
    }

    @Given("the decision model will answer NEEDS_CLARIFICATION missing {string}")
    public void theDecisionModelWillAnswerNeedsClarification(String missing) {
        this.judge.respondsWithJson(verdict("NEEDS_CLARIFICATION", List.of(missing), List.of()));
    }

    @Given("a run paused on {string} awaiting answers")
    public void aRunPausedAwaitingAnswers(String requirement) {
        startARunThatNeedsAnswers(requirement, "retention period");
    }

    @Given("a run paused on {string} that already asked about {string}")
    public void aRunPausedThatAlreadyAskedAbout(String requirement, String topic) {
        startARunThatNeedsAnswers(requirement, topic);
        assertThat(waitingNotice().questions()).containsExactly(topic);
    }

    @Given("a run on {string} that has asked for answers in {int} clarification rounds")
    public void aRunThatHasAskedForAnswers(String requirement, int rounds) {
        startARunThatNeedsAnswers(requirement, "retention period");
        for (int round = 2; round <= rounds; round++) {
            theDecisionModelWillAnswerNeedsClarification("retention period");
            assertThat(this.intake.accept(answer("not decided yet")).status()).isEqualTo(RunStatus.WAITING);
        }
    }

    @Given("a completed run for {string}")
    public void aCompletedRunFor(String requirement) {
        scriptARunThatCompletes(requirement);
        RunResult completed = this.driver.run(RunRequest.of(this.work));
        assertThat(completed.status()).as("reason: %s", completed.reason()).isEqualTo(RunStatus.COMPLETED);
    }

    /** By a run when the scenario scripted one, and otherwise by the readiness agent alone. */
    @When("the requirements are evaluated")
    public void theRequirementsAreEvaluated() {
        if (this.evaluatedByARun) {
            this.result = this.driver.run(RunRequest.of(this.work));
            return;
        }
        String requirements = board().requirements().orElseThrow();
        try {
            this.verdict = this.catalog.require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class)
                    .run(new RequirementsDocument(requirements), new AgentSession(this.work));
        }
        catch (StepFailureException refused) {
            this.failure = refused;
        }
    }

    /** The model asks for the unlisted tool by name, then answers. The step runs as a run would run it. */
    @When("the decision step runs")
    public void theDecisionStepRuns() {
        this.unlistedCallsBefore = this.unlistedTool.calls();
        this.judge.respondsWithToolCall(this.unlistedTool.name(), "{\"environment\":\"production\"}")
                .respondsWithJson(verdict("READY", List.of(), List.of("AC-1")));
        RequirementsDocument requirements = new RequirementsDocument(board().requirements().orElseThrow());
        Agent<RequirementsDocument, ReadinessVerdict> readiness = this.catalog.require(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        this.steps.run(StepKey.of(AgentId.READINESS, 1), StepHistory.empty(),
                attempt -> readiness.run(requirements, new AgentSession(this.work).withAttempt(attempt)),
                AttemptListener.none());
    }

    /** An answer lets the next round run, and its verdict misses the same item. */
    @When("the decision model asks about {string} again")
    public void theDecisionModelAsksAboutAgain(String topic) {
        theDecisionModelWillAnswerNeedsClarification(topic);
        this.noticesBefore = notices().size();
        this.result = this.intake.accept(answer("not decided yet"));
    }

    /** Unless the scenario scripted the next verdict, the judge still needs answers and the run waits again. */
    @When("the answer {string} arrives")
    public void theAnswerArrives(String text) {
        if (this.judge.isScriptExhausted()) {
            theDecisionModelWillAnswerNeedsClarification("retention period");
        }
        this.answer = text;
        this.noticesBefore = notices().size();
        this.result = this.intake.accept(answer(text));
    }

    @Then("the verdict is {word}")
    public void theVerdictIs(String status) {
        assertThat(this.failure).as("the evaluation failed").isNull();
        assertThat(this.verdict.status()).isEqualTo(ReadinessStatus.valueOf(status));
    }

    @Then("the verdict cites {string}")
    public void theVerdictCites(String criterion) {
        assertThat(this.verdict.criteriaChecklist()).contains(criterion);
    }

    @Then("{string} is listed as missing")
    public void isListedAsMissing(String missing) {
        assertThat(this.verdict.missing()).contains(missing);
    }

    @Then("the first missing item is {string}")
    public void theFirstMissingItemIs(String item) {
        assertThat(this.verdict.missing()).first().isEqualTo(item);
    }

    @Then("{string} is never called")
    public void isNeverCalled(String tool) {
        assertThat(tool).isEqualTo(this.unlistedTool.name());
        assertThat(this.judge.callCount()).as("the model asked for it").isPositive();
        assertThat(this.unlistedTool.calls()).isEqualTo(this.unlistedCallsBefore);
    }

    @Then("the answer is written to memory")
    public void theAnswerIsWrittenToMemory() {
        assertThat(this.memory.visible(this.work, MemoryId.PRIOR_QA)).anySatisfy(entry -> {
            assertThat(entry.payload()).contains(this.answer);
            assertThat(entry.producer()).isEqualTo(Producer.human());
        });
    }

    @Then("the requirements are evaluated again")
    public void theRequirementsAreEvaluatedAgain() {
        assertThat(board().succeeded(StepKey.of(AgentId.READINESS, 2))).as("a second readiness round").isPresent();
        assertThat(this.judge.lastPrompt().getUserMessage().getText()).contains(this.answer);
    }

    /** The notice asks the verdict's first missing items, as many as a round asks. */
    @Then("at most {int} questions are published")
    public void atMostQuestionsArePublished(int most) {
        assertThat(waitingNotice().questions())
                .containsExactlyElementsOf(this.missing.subList(0, Math.min(most, this.missing.size())));
    }

    @Then("the run is paused awaiting answers")
    public void theRunIsPausedAwaitingAnswers() {
        assertThat(this.result.status()).isEqualTo(RunStatus.WAITING);
        assertThat(this.result.reason()).isEqualTo(RunState.AWAITING_ANSWERS);
    }

    /** The next round waits for answers again, and its notice asks nothing an earlier one asked. */
    @Then("no duplicate question is published")
    public void noDuplicateQuestionIsPublished() {
        assertThat(this.result.state().awaitingAnswers()).isTrue();
        List<StatusNotice> published = notices();
        assertThat(published.subList(this.noticesBefore, published.size()))
                .filteredOn(notice -> notice.work().equals(this.work))
                .singleElement()
                .satisfies(notice -> assertThat(notice.questions()).isEmpty());
    }

    @Then("the run is escalated to a human")
    public void theRunIsEscalatedToAHuman() {
        assertThat(this.result.status()).isEqualTo(RunStatus.ESCALATED);
        assertThat(this.result.reason()).isEqualTo("clarification-rounds");
    }

    /** A run asks for answers by publishing that it is waiting. */
    @Then("no further question is published")
    public void noFurtherQuestionIsPublished() {
        List<StatusNotice> published = notices();
        assertThat(published.subList(this.noticesBefore, published.size()))
                .filteredOn(notice -> notice.work().equals(this.work))
                .extracting(StatusNotice::status)
                .containsExactly(RunStatus.ESCALATED);
    }

    @Then("no application meter carries a session or requirement identifier")
    public void noApplicationMeterCarriesAnIdentifier() {
        String scrape = this.skeleton.scrape();
        assertThat(scrape).as("no meter at all names the work").doesNotContain(this.work.value());
        Matcher sample = APP_SAMPLE.matcher(scrape);
        int samples = 0;
        while (sample.find()) {
            samples++;
            Matcher label = LABEL.matcher(sample.group(2));
            while (label.find()) {
                assertThat(label.group(1)).as("a label on %s", sample.group(1))
                        .satisfiesAnyOf(key -> assertThat(AppMeters.ALLOWED_TAG_KEYS).contains(key),
                                key -> assertThat(EXPOSITION_LABELS).contains(key));
                assertThat(label.group(2)).as("label %s on %s", label.group(1), sample.group(1))
                        .doesNotContain(this.scenario);
            }
        }
        assertThat(samples).as("the run recorded application meters").isPositive();
    }

    private void scriptARunThatCompletes(String requirement) {
        post(newWork(requirement), FETCHER, MemoryId.REQUIREMENTS,
                "Invoices are charged monthly. AC-1: an invoice is charged each month.");
        theDecisionModelWillAnswerReadyCiting("AC-1");
        this.judge.respondsWith(WorkflowSteps.CATALOG);
        this.design.respondsWith(WorkflowSteps.componentDraft("Billing"))
                .respondsWith(WorkflowSteps.RISKS)
                .respondsWith(WorkflowSteps.TASKS);
        this.judge.respondsWith(WorkflowSteps.TRACE);
        this.design.respondsWith(WorkflowSteps.TECHNICAL);
    }

    private void startARunThatNeedsAnswers(String requirement, String missing) {
        post(newWork(requirement), FETCHER, MemoryId.REQUIREMENTS, RETENTION);
        theDecisionModelWillAnswerNeedsClarification(missing);
        assertThat(this.driver.run(RunRequest.of(this.work)).status()).isEqualTo(RunStatus.WAITING);
    }

    /** The newest notice of this scenario's run waiting for answers. */
    private StatusNotice waitingNotice() {
        return notices().stream()
                .filter(notice -> notice.work().equals(this.work) && notice.status() == RunStatus.WAITING)
                .reduce((earlier, later) -> later)
                .orElseThrow(() -> new AssertionError("No waiting notice for " + this.work.value()));
    }

    private WorkId newWork(String requirement) {
        this.work = new WorkId(requirement + "-" + this.scenario);
        return this.work;
    }

    private IntakeMessage answer(String text) {
        return new IntakeMessage(this.work, IntakeMessage.Kind.ANSWER, text, List.of());
    }

    private List<StatusNotice> notices() {
        assertThat(this.notice).as("the local profile records notices in the process")
                .isInstanceOf(InMemoryRunNotice.class);
        return ((InMemoryRunNotice) this.notice).published();
    }

    private RunBoard board() {
        return new RunBoard(this.memory, this.codec, this.work);
    }

    private void post(WorkId work, Producer producer, MemoryId slice, String text) {
        String posted = slice == MemoryId.REQUIREMENTS && !text.contains("https://") ? text + REPOSITORY : text;
        this.memory.append(work, this.memory.head(work), producer, List.of(new NewEntry(slice, "String", posted)));
    }

    private static Map<String, Object> verdict(String status, List<String> missing, List<String> cited) {
        return Map.of("status", status, "confidence", 0.9, "missing", missing, "criteriaChecklist", cited,
                "rationale", "scripted");
    }
}
