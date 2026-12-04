package com.davidparry.factory.live;

import java.util.List;
import java.util.concurrent.TimeUnit;

import com.embabel.agent.api.common.ExecutingOperationContext;
import com.embabel.common.textio.template.TemplateRenderer;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.ai.observation.conventions.AiObservationMetricNames;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.LocalOllama;

import static com.davidparry.factory.contract.ContractNames.unique;
import static com.davidparry.factory.live.GoldenSet.COMPLETE_STORY;
import static com.davidparry.factory.live.GoldenSet.COMPLETE_STORY_DRAFT;
import static com.davidparry.factory.live.GoldenSet.CONTRADICTORY_SHIPPING;
import static com.davidparry.factory.live.GoldenSet.UNDEFINED_RETENTION;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The readiness review, the traceability report, the component draft and the task plan on real
 * models in the local Ollama runtime.
 *
 * <p>Opt-in with {@code mvn verify -Pollama}. Every other suite answers with
 * {@code ScriptedChatModel}; this one checks what a script cannot: that a real model returns JSON
 * our records parse, that the judge separates the golden set the way {@code readiness.feature}
 * expects and traces its draft, that design's tasks each have their own id and cite only the ids
 * that draft cites, and that Spring AI reports the real calls. Both roles run on Ollama here, so
 * design's Anthropic model is not used. Choose other pulled models with {@code -Dlive.decision.model}
 * and {@code -Dlive.design.model}.
 */
@SpringBootTest
@Timeout(value = 5, unit = TimeUnit.MINUTES)
class ReviewOllamaIT {

    private static final Logger log = LoggerFactory.getLogger(ReviewOllamaIT.class);

    private static final String DECISION_MODEL = System.getProperty("live.decision.model", "qwen3.6:35b-a3b-nvfp4");

    private static final String DESIGN_MODEL = System.getProperty("live.design.model",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    @Autowired
    private ObjectProvider<ExecutingOperationContext> contexts;

    @Autowired
    private AgentPacks packs;

    @Autowired
    private TemplateRenderer templates;

    @Autowired
    private Runs runs;

    @Autowired
    private MeterRegistry meters;

    private LiveSteps steps;

    @BeforeAll
    static void bothModelsArePulled() {
        OLLAMA.requirePulled(DECISION_MODEL, DESIGN_MODEL);
    }

    @DynamicPropertySource
    static void runBothRolesOnLocalModels(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("factory.models.decision.model", () -> DECISION_MODEL);
        registry.add("factory.models.design.provider", () -> "ollama");
        registry.add("factory.models.design.model", () -> DESIGN_MODEL);
        // Effort is Claude's. Claude's 16000 output tokens would also leave no room for a prompt in
        // half of a local 32K window, and with thinking off the draft needs far less.
        registry.add("factory.models.design.effort", () -> "");
        registry.add("factory.models.design.max-tokens", () -> 4096);
        registry.add("factory.models.design.num-ctx", () -> 32768);
        // Ollama caches by itself and takes no cache key; num-ctx bounds its prompt instead.
        registry.add("factory.models.design.prompt-cache", () -> "");
        registry.add("factory.models.design.max-prompt-tokens", () -> "");
        // The golden set measures these two models; a fallback would answer for a failing one.
        registry.add("factory.models.design.fallbacks", () -> "");
    }

    @BeforeEach
    void steps() {
        this.steps = new LiveSteps(this.contexts, this.packs, this.templates);
    }

    @Test
    void aCompleteStoryIsReady() {
        ReadinessVerdict verdict = review(COMPLETE_STORY);

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.READY);
    }

    @Test
    void anUndefinedRetentionPeriodNeedsClarificationAndIsNamedAsMissing() {
        ReadinessVerdict verdict = review(UNDEFINED_RETENTION);

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
        assertThat(verdict.missing()).as("the question loop needs to know what to ask")
                .anySatisfy(item -> assertThat(item).containsIgnoringCase("retention"));
    }

    @Test
    void contradictoryCriteriaAreNeverReady() {
        ReadinessVerdict verdict = review(CONTRADICTORY_SHIPPING);

        assertThat(verdict.status()).isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION);
    }

    /**
     * A run of the story that leaves its retention period open: the judge's verdict and its attempt
     * are on the run's blackboard while it waits for the answer, and the one real call is timed and
     * its tokens counted.
     */
    @Test
    void theReviewIsWrittenToTheBlackboardAndReported() {
        WorkId work = new WorkId(unique("live-review"));
        double appendedBefore = counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome",
                "appended");
        long callsBefore = modelCalls(DECISION_MODEL);
        double tokensBefore = tokens(DECISION_MODEL);

        RunResult result = this.runs.start(RunRequest.of(work), UNDEFINED_RETENTION);

        assertThat(result.status()).as(result.reason()).isEqualTo(RunStatus.WAITING);
        List<Object> board = this.runs.board(work).orElseThrow();
        assertThat(board).filteredOn(ReadinessVerdict.class::isInstance).singleElement()
                .satisfies(verdict -> assertThat(((ReadinessVerdict) verdict).status())
                        .isEqualTo(ReadinessStatus.NEEDS_CLARIFICATION));
        assertThat(board).filteredOn(StepAttempt.class::isInstance).singleElement()
                .satisfies(attempt -> {
                    assertThat(((StepAttempt) attempt).agent()).isEqualTo(AgentId.READINESS.value());
                    assertThat(((StepAttempt) attempt).succeeded()).isTrue();
                    assertThat(((StepAttempt) attempt).model()).isEqualTo(DECISION_MODEL);
                });
        assertThat(counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome", "appended")
                - appendedBefore).as("the attempt is written by the readiness step").isEqualTo(1);
        assertThat(modelCalls(DECISION_MODEL) - callsBefore).as("Spring AI times the real model call").isEqualTo(1);
        assertThat(tokens(DECISION_MODEL) - tokensBefore).as("and counts its tokens").isPositive();
    }

    @Test
    void theTraceabilityReportListsTheIdsTheDraftCites() {
        TraceabilityReport report = this.steps.ask(AgentId.TRACEABILITY, TraceabilityReport.class, COMPLETE_STORY,
                COMPLETE_STORY_DRAFT);

        log.info("traceability on {} listed {}", DECISION_MODEL, report.coveredRequirementIds());
        assertThat(report.coveredRequirementIds()).containsOnly("AC-1", "AC-2", "AC-3");
    }

    @Test
    void eachTaskHasItsOwnIdAndCitesAnIdTheDraftCites() {
        TaskPlan plan = this.steps.ask(AgentId.DESIGN_TASK_PLAN, TaskPlan.class, COMPLETE_STORY, COMPLETE_STORY_DRAFT);

        log.info("design.task-plan on {} wrote {}", DESIGN_MODEL,
                plan.tasks().stream().map(task -> task.id() + " cites " + task.requirementId()).toList());
        assertThat(plan.tasks()).isNotEmpty()
                .allSatisfy(task -> assertThat(task.requirementId()).isIn("AC-1", "AC-2", "AC-3"));
        assertThat(plan.tasks()).extracting(TaskPlan.Task::id).doesNotHaveDuplicates();
    }

    @Test
    void theDesignDraftNamesTheAuditComponentTheStoryAsksFor() {
        long callsBefore = modelCalls(DESIGN_MODEL);

        ComponentDraft draft = this.steps.ask(AgentId.DESIGN_COMPONENTS, ComponentDraft.class, COMPLETE_STORY, null);

        log.info("design.components on {} drafted {}: {}", DESIGN_MODEL, draft.names(), draft.rationale());
        assertThat(draft.names()).as("AC-3 asks for an audit record")
                .anySatisfy(name -> assertThat(name).containsIgnoringCase("audit"));
        assertThat(modelCalls(DESIGN_MODEL) - callsBefore).as("design ran on its own local model").isEqualTo(1);
    }

    private ReadinessVerdict review(String requirements) {
        ReadinessVerdict verdict = this.steps.review(requirements);
        log.info("readiness on {} judged {} as {} (confidence {}, missing {}, cited {}): {}", DECISION_MODEL,
                requirements.lines().findFirst().orElse(""), verdict.status(), verdict.confidence(), verdict.missing(),
                verdict.criteriaChecklist(), verdict.rationale());
        return verdict;
    }

    /** The timer is named after the observation, not after {@code AiObservationMetricNames.OPERATION_DURATION}. */
    private long modelCalls(String model) {
        return this.meters.find(DefaultChatModelObservationConvention.DEFAULT_NAME)
                .tag(ChatModelObservationDocumentation.LowCardinalityKeyNames.REQUEST_MODEL.asString(), model)
                .timers()
                .stream()
                .mapToLong(Timer::count)
                .sum();
    }

    private double tokens(String model) {
        return this.meters.find(AiObservationMetricNames.TOKEN_USAGE.value())
                .tag(ChatModelObservationDocumentation.LowCardinalityKeyNames.REQUEST_MODEL.asString(), model)
                .counters()
                .stream()
                .mapToDouble(Counter::count)
                .sum();
    }

    private double counter(String name, String... tags) {
        Counter counter = this.meters.find(name).tags(tags).counter();
        return counter == null ? 0 : counter.count();
    }
}
