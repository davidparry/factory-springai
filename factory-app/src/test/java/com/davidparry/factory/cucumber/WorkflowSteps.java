package com.davidparry.factory.cucumber;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Autowired;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.adapter.pass.QuestionsRequest;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.PassReplies;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.ScriptedModels;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Runs started and answered through {@link Runs} on scripted models, read back from their
 * blackboards and from the meters each scenario moved. The judge and the local design fallback
 * answer from the Ollama script, Claude from the Anthropic one, so a scenario scripts each step it
 * expects, in the order the run calls them.
 */
public class WorkflowSteps {

    /** How the judge's prompt opens; the traceability check on the judge's model starts otherwise. */
    static final String JUDGE = "You are the readiness judge";

    private static final String DEFAULT_REQUIREMENTS = "Invoices are charged monthly. AC-1: an invoice is charged each month.";

    @Autowired
    private Runs runs;

    @Autowired
    private ScriptedModels.Scripts scripts;

    @Autowired
    private CucumberSpringConfiguration.Scenarios scenarios;

    @Autowired
    private MeterRegistry registry;

    private final Map<String, String> requirements = new HashMap<>();

    private Map<Meter.Id, Double> baseline = Map.of();

    private WorkId work;

    private RunResult result;

    @Before(order = 0)
    public void forgetTheLastScenario() {
        this.scripts.reset();
        this.scenarios.forget();
        this.baseline = counts();
    }

    @Given("work {string} has requirements {string}")
    public void workHasRequirements(String work, String text) {
        this.requirements.put(work, text);
    }

    @Given("work {string} has requirements of {int} words")
    public void workHasRequirementsOfWords(String work, int words) {
        this.requirements.put(work, words(words));
    }

    @Given("the judge answers {string}")
    public void theJudgeAnswers(String status) {
        judge().respondsWith(verdict(status));
    }

    @Given("the judge answers {string} citing {string}")
    public void theJudgeAnswersCiting(String status, String criterion) {
        judge().respondsWith(verdict(status, List.of(), List.of(criterion)));
    }

    @Given("the judge answers {string} citing nothing")
    public void theJudgeAnswersCitingNothing(String status) {
        judge().respondsWith(verdict(status, List.of(), List.of()));
    }

    @Given("the judge answers {string} missing {string}")
    public void theJudgeAnswersMissing(String status, String missing) {
        theJudgeAnswersMissingTimes(status, missing, 1);
    }

    @Given("the judge answers {string} missing {string} {int} times")
    public void theJudgeAnswersMissingTimes(String status, String missing, int times) {
        for (int i = 0; i < times; i++) {
            judge().respondsWith(verdict(status, List.of(missing), List.of()));
        }
    }

    @Given("the judge answers {string} using {int} prompt and {int} completion tokens")
    public void theJudgeAnswersUsing(String status, int prompt, int completion) {
        judge().respondsWithUsage(verdict(status), prompt, completion);
    }

    @Given("the judge's provider is unavailable once, then the judge answers {string}")
    public void theJudgesProviderIsUnavailableOnce(String status) {
        judge().fails(new TransientAiException("503 - busy"));
        theJudgeAnswers(status);
    }

    @Given("the judge's provider is unavailable {int} times")
    public void theJudgesProviderIsUnavailable(int times) {
        for (int i = 0; i < times; i++) {
            judge().fails(new TransientAiException("503 - busy"));
        }
    }

    @Given("the judge calls {string}, then answers {string}")
    public void theJudgeCallsThenAnswers(String tool, String status) {
        judge().respondsWithToolCall(tool, "{}");
        theJudgeAnswers(status);
    }

    @Given("the design model names the components {string}")
    public void theDesignModelNamesTheComponents(String name) {
        design().respondsWith(draft(name)).respondsWith(PassReplies.RISKS).respondsWith(PassReplies.PLAN)
                .respondsWith(PassReplies.technical());
        judge().respondsWith(PassReplies.REPORT);
    }

    @Given("the design model names the components {string} using {int} prompt and {int} completion tokens")
    public void theDesignModelNamesTheComponentsUsing(String name, int prompt, int completion) {
        design().respondsWithUsage(draft(name), prompt, completion).respondsWith(PassReplies.RISKS)
                .respondsWith(PassReplies.PLAN).respondsWith(PassReplies.technical());
        judge().respondsWith(PassReplies.REPORT);
    }

    @Given("the local design fallback names the components {string}")
    public void theLocalDesignFallbackNamesTheComponents(String name) {
        judge().respondsWith(draft(name)).respondsWith(PassReplies.RISKS).respondsWith(PassReplies.PLAN)
                .respondsWith(PassReplies.REPORT).respondsWith(PassReplies.technical());
    }

    @Given("the local design fallback names the components {string} for {string} only")
    public void theLocalDesignFallbackNamesTheComponentsFor(String name, String agent) {
        assertThat(agent).as("the first design step").isEqualTo("design.components");
        judge().respondsWith(draft(name)).respondsWith(PassReplies.REPORT);
        design().respondsWith(PassReplies.RISKS).respondsWith(PassReplies.PLAN).respondsWith(PassReplies.technical());
    }

    @Given("the design model invents a task with no source requirement")
    public void theDesignModelInventsATask() {
        design().respondsWith(draft("Billing")).respondsWith(PassReplies.RISKS);
        for (int i = 0; i < 6; i++) {
            design().respondsWith(PassReplies.UNTRACED);
        }
    }

    @When("the run for work {string} starts")
    public void theRunStarts(String work) {
        start(RunRequest.of(new WorkId(work)).at(PassReplies.application()));
    }

    @When("the run for work {string} in product {string} starts")
    public void theRunInProductStarts(String work, String product) {
        start(RunRequest.of(new WorkId(work), new ContextId(product)).at(PassReplies.application()));
    }

    @Given("the run for work {string} has completed")
    public void theRunHasCompleted(String work) {
        theRunStarts(work);
        theRunIs("completed");
    }

    @Given("a run for work {string} in product {string} completed after the answer {string}")
    public void aRunCompletedAfterTheAnswer(String work, String product, String answer) {
        this.requirements.putIfAbsent(work, DEFAULT_REQUIREMENTS);
        theJudgeAnswers("NEEDS_CLARIFICATION");
        theRunInProductStarts(work, product);
        theRunIsFor("waiting", "awaiting-answers");
        theJudgeAnswers("READY");
        theDesignModelNamesTheComponents("Billing");
        theAnswerArrives(answer, work);
        theRunIs("completed");
    }

    @When("the answer {string} arrives for work {string}")
    public void theAnswerArrives(String text, String work) {
        this.work = new WorkId(work);
        this.result = this.runs.answer(this.work, text);
    }

    @When("an answer of {int} words arrives for work {string}")
    public void anAnswerOfWordsArrives(int words, String work) {
        theAnswerArrives(words(words), work);
    }

    @Given("the factory restarts")
    public void theFactoryRestarts() {
        this.scenarios.restart();
    }

    @Given("the run for work {string} was stopped by a restart as {string} began")
    public void theRunWasStoppedByARestart(String work, String agent) {
        this.scenarios.stopAt(agent);
        Throwable stopped = catchThrowable(() -> theRunStarts(work));
        assertThat(stopped).isInstanceOf(CucumberSpringConfiguration.Restart.class);
        theFactoryRestarts();
    }

    @Then("the run is {string}")
    public void theRunIs(String status) {
        RunState state = state();
        assertThat(state.status().code()).as("reason: %s", state.reason()).isEqualTo(status);
    }

    @Then("the run is {string} for {string}")
    public void theRunIsFor(String status, String reason) {
        theRunIs(status);
        assertThat(state().reason()).isEqualTo(reason);
    }

    @Then("step {string} was attempted {int} time(s)")
    public void stepWasAttempted(String agent, int times) {
        assertThat(attempts(agent)).as("tries at %s", agent).hasSize(times);
    }

    @Then("step {string} was answered by {string}")
    public void stepWasAnsweredBy(String agent, String model) {
        assertThat(attempts(agent).stream().filter(StepAttempt::succeeded).toList()).as("tries at %s", agent)
                .isNotEmpty().last().extracting(StepAttempt::model).isEqualTo(model);
    }

    @Then("the judge was called {int} time(s)")
    public void theJudgeWasCalled(int times) {
        assertThat(judgePrompts()).hasSize(times);
    }

    @Then("Anthropic was called {int} time(s)")
    public void anthropicWasCalled(int times) {
        assertThat(design().callCount()).isEqualTo(times);
    }

    @Then("Anthropic was not called")
    public void anthropicWasNotCalled() {
        anthropicWasCalled(0);
    }

    @Then("no agent's model was called")
    public void noAgentsModelWasCalled() {
        for (ModelProvider provider : ModelProvider.values()) {
            assertThat(this.scripts.of(provider).callCount()).as("calls to %s", provider).isZero();
        }
    }

    @Then("the judge's prompt contains {string}")
    public void theJudgesPromptContains(String text) {
        assertThat(judgePrompt()).contains(text);
    }

    @Then("the judge's prompt does not contain {string}")
    public void theJudgesPromptDoesNotContain(String text) {
        assertThat(judgePrompt()).doesNotContain(text);
    }

    @Then("the run's blackboard holds the answer {string}")
    public void theBlackboardHoldsTheAnswer(String text) {
        assertThat(board(PriorAnswer.class)).extracting(PriorAnswer::text).contains(text);
    }

    @Then("the verdict is {string}")
    public void theVerdictIs(String status) {
        assertThat(verdict().status()).hasToString(status);
    }

    @Then("the verdict cites {string}")
    public void theVerdictCites(String criterion) {
        assertThat(verdict().criteriaChecklist()).contains(criterion);
    }

    @Then("{string} is asked about")
    public void isAskedAbout(String question) {
        assertThat(board(QuestionsRequest.class)).as("the questions the run waits on").isNotEmpty().last()
                .satisfies(waiting -> assertThat(waiting.getPayload()).contains(question));
    }

    @Then("{int} attempt(s) at step {string} is/are counted with outcome {string}")
    public void attemptsAreCounted(int times, String agent, String outcome) {
        assertThat(counted(AppMeters.STEP_ATTEMPT, "step", agent, "outcome", outcome)).isEqualTo(times);
    }

    @Then("{int} schema retries are counted for step {string}")
    public void schemaRetriesAreCounted(int times, String agent) {
        assertThat(counted(AppMeters.SCHEMA_RETRY, "step", agent)).isEqualTo(times);
    }

    @Then("a guardrail violation is counted for rule {string}")
    public void aGuardrailViolationIsCounted(String rule) {
        assertThat(counted(AppMeters.GUARDRAIL_VIOLATION, "rule", rule)).isPositive();
    }

    @Then("the run status {string} is counted")
    public void theRunStatusIsCounted(String status) {
        assertThat(counted(AppMeters.RUN_STATUS, "status", status)).isPositive();
    }

    @Then("the run waited for answers {int} times")
    public void theRunWaitedForAnswers(int times) {
        assertThat(counted(AppMeters.RUN_STATUS, "status", "waiting")).isEqualTo(times);
    }

    @Then("Embabel counts {int} requests to model {string}")
    public void embabelCountsRequests(int times, String model) {
        assertThat(counted("embabel.llm.requests.total", "model", model)).isEqualTo(times);
    }

    /** The run that started or was answered last. */
    WorkId work() {
        assertThat(this.work).as("the scenario started a run").isNotNull();
        return this.work;
    }

    RunState state() {
        return this.runs.state(work()).orElseThrow();
    }

    /** What the run's blackboard holds of {@code type}, oldest first. */
    <T> List<T> board(Class<T> type) {
        return this.runs.board(work()).orElseThrow().stream().filter(type::isInstance).map(type::cast).toList();
    }

    List<StepAttempt> attempts(String agent) {
        return board(StepAttempt.class).stream().filter(attempt -> attempt.agent().equals(agent)).toList();
    }

    ScriptedChatModel judge() {
        return this.scripts.of(ModelProvider.OLLAMA);
    }

    ScriptedChatModel design() {
        return this.scripts.of(ModelProvider.ANTHROPIC);
    }

    List<Prompt> judgePrompts() {
        return judge().recordedPrompts().stream().filter(prompt -> prompt.getContents().contains(JUDGE)).toList();
    }

    /** Every message of the judge's last prompt. */
    String judgePrompt() {
        List<Prompt> prompts = judgePrompts();
        assertThat(prompts).as("the judge was called").isNotEmpty();
        return prompts.getLast().getContents();
    }

    void start(RunRequest request) {
        this.work = request.work();
        this.result = this.runs.start(request, this.requirements.get(request.work().value()));
    }

    /**
     * How much the counters and timers named {@code name} with {@code tags} moved in this scenario:
     * their counts now, less what they were when it began.
     */
    double counted(String name, String... tags) {
        Predicate<Meter.Id> matching = id -> {
            for (int i = 0; i < tags.length; i += 2) {
                if (!tags[i + 1].equals(id.getTag(tags[i]))) {
                    return false;
                }
            }
            return true;
        };
        return counts().entrySet().stream()
                .filter(meter -> meter.getKey().getName().equals(name) && matching.test(meter.getKey()))
                .mapToDouble(meter -> meter.getValue() - this.baseline.getOrDefault(meter.getKey(), 0.0))
                .sum();
    }

    private Map<Meter.Id, Double> counts() {
        return this.registry.getMeters().stream()
                .filter(meter -> meter instanceof Counter || meter instanceof Timer)
                .collect(Collectors.toMap(Meter::getId, meter -> meter instanceof Counter counter ? counter.count()
                        : (double) ((Timer) meter).count(), Double::sum));
    }

    private ReadinessVerdict verdict() {
        List<ReadinessVerdict> verdicts = board(ReadinessVerdict.class);
        assertThat(verdicts).as("verdicts on the board").isNotEmpty();
        return verdicts.getLast();
    }

    static String verdict(String status) {
        return "READY".equals(status) ? verdict(status, List.of(), List.of("AC-1"))
                : verdict(status, List.of("currency"), List.of());
    }

    static String verdict(String status, List<String> missing, List<String> cited) {
        return JsonFixtures.toJson(Map.of("status", status, "confidence", 0.9, "missing", missing,
                "criteriaChecklist", cited, "rationale", "scripted"));
    }

    /** A draft whose one component, named {@code name}, cites AC-1. */
    static String draft(String name) {
        return JsonFixtures.toJson(Map.of("components", List.of(Map.of("id", name.toLowerCase(java.util.Locale.ROOT),
                "name", name, "responsibility", name, "requirementIds", List.of("AC-1"))), "rationale", "scripted"));
    }

    private static String words(int count) {
        return IntStream.range(0, count).mapToObj(i -> "requirement").collect(Collectors.joining(" "));
    }
}
