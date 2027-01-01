package com.davidparry.factory.live;

import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.ai.observation.conventions.AiObservationMetricNames;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TaskPlanBrief;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.LocalOllama;
import com.davidparry.factory.testsupport.Sessions;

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
 * that draft cites, and that Spring AI reports the real calls. Both roles run on Ollama here, so design's
 * Anthropic model is not used. Choose other pulled models with {@code -Dlive.decision.model} and
 * {@code -Dlive.design.model}; a model missing from {@code models/profiles.yml} also needs
 * {@code -Dfactory.models.profiles.[<model>].context-window}, {@code .max-output-tokens} and
 * {@code .digest}: {@code sha256:} and the 64-digit digest Ollama's {@code /api/tags} reports for
 * it, whose first 12 digits {@code ollama list} shows as its ID.
 */
@SpringBootTest
@Timeout(value = 5, unit = TimeUnit.MINUTES)
class ReviewOllamaIT {

    private static final Logger log = LoggerFactory.getLogger(ReviewOllamaIT.class);

    /** The judge the ollama-judge and cloudfoundry profiles ship. */
    private static final String DECISION_MODEL = System.getProperty("live.decision.model", "qwen3:8b-q4_K_M");

    private static final String DESIGN_MODEL = System.getProperty("live.design.model",
            "qwen3.6:35b-a3b-coding-mtp-q4_K_M");

    private static final LocalOllama OLLAMA = LocalOllama.fromEnvironment();

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private MemoryStore memory;

    @Autowired
    private MemoryCodec codec;

    @Autowired
    private MeterRegistry meters;

    @Autowired
    private ModelLimitsVerifier limits;

    @BeforeAll
    static void bothModelsArePulled() {
        OLLAMA.requirePulled(DECISION_MODEL, DESIGN_MODEL);
    }

    @DynamicPropertySource
    static void runBothRolesOnLocalModels(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", OLLAMA::baseUrl);
        registry.add("factory.models.allowed", () -> DECISION_MODEL + "," + DESIGN_MODEL);
        registry.add("factory.models.decision.model", () -> DECISION_MODEL);
        registry.add("factory.models.design.provider", () -> "ollama");
        registry.add("factory.models.design.model", () -> DESIGN_MODEL);
        // Effort is Claude's. Claude's 16000 output tokens would also leave no room for a prompt in
        // half of a local 32K window, and with thinking off the draft needs far less.
        registry.add("factory.models.design.effort", () -> "");
        registry.add("factory.models.design.max-tokens", () -> 4096);
        // The golden set measures these two models; a fallback would answer for a failing one.
        registry.add("factory.models.design.fallbacks", () -> "");
        registry.add("factory.models.review.provider", () -> "ollama");
        registry.add("factory.models.review.model", () -> DESIGN_MODEL);
        registry.add("factory.models.review.effort", () -> "");
        registry.add("factory.models.review.max-tokens", () -> 4096);
        registry.add("factory.models.review.fallbacks", () -> "");
        registry.add("factory.models.verify-limits", () -> true);
    }

    @Test
    void ollamaAgreesWithBothProfiles() {
        for (ModelRole role : ModelRole.values()) {
            ModelLimitsVerifier.RoleLimits limits = this.limits.check(role);

            log.info("{} on {}: {} ({})", role, limits.model(), limits.status(), limits.detail());
            assertThat(limits.status()).as(limits.detail()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
        }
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

    @Test
    void theReviewIsWrittenToTheBoardAndReported() {
        AgentSession session = Sessions.fresh();
        double appendedBefore = counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome",
                "appended");
        long callsBefore = modelCalls(DECISION_MODEL);
        double tokensBefore = tokens(DECISION_MODEL);

        GoldenSet.posted(this.memory, session.workId(), COMPLETE_STORY);
        ReadinessVerdict verdict = readiness().run(new RequirementsDocument(COMPLETE_STORY), session);

        assertThat(this.memory.history(session.workId())).filteredOn(entry -> entry.slice().equals(MemoryId.DECISIONS))
                .singleElement().satisfies(entry -> {
            assertThat(entry.slice()).isEqualTo(MemoryId.DECISIONS);
            assertThat(entry.producer()).isEqualTo(Producer.agent(AgentId.READINESS.value()));
            assertThat(this.codec.decode(entry, ReadinessVerdict.class)).isEqualTo(verdict);
        });
        assertThat(counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome", "appended")
                - appendedBefore).isEqualTo(1);
        assertThat(modelCalls(DECISION_MODEL) - callsBefore).as("Spring AI times the real model call").isEqualTo(1);
        assertThat(tokens(DECISION_MODEL) - tokensBefore).as("and counts its tokens").isPositive();
    }

    @Test
    void theTraceabilityReportListsTheIdsTheDraftCites() {
        AgentSession session = Sessions.fresh();
        GoldenSet.drafted(this.memory, this.codec, session.workId());

        TraceabilityReport report = this.catalog
                .require(AgentId.TRACEABILITY, RequirementsAndDraft.class, TraceabilityReport.class)
                .run(new RequirementsAndDraft(COMPLETE_STORY, COMPLETE_STORY_DRAFT), session);

        log.info("traceability on {} listed {}", DECISION_MODEL, report.coveredRequirementIds());
        assertThat(report.coveredRequirementIds()).containsOnly("AC-1", "AC-2", "AC-3");
    }

    @Test
    void eachTaskHasItsOwnIdAndCitesAnIdTheDraftCites() {
        AgentSession session = Sessions.fresh();
        GoldenSet.drafted(this.memory, this.codec, session.workId());

        TaskPlan plan = this.catalog.require(AgentId.DESIGN_TASK_PLAN, TaskPlanBrief.class, TaskPlan.class)
                .run(new TaskPlanBrief(COMPLETE_STORY, COMPLETE_STORY_DRAFT), session);

        log.info("design.task-plan on {} wrote {}", DESIGN_MODEL,
                plan.tasks().stream().map(task -> task.id() + " cites " + task.requirementId()).toList());
        assertThat(plan.tasks()).isNotEmpty()
                .allSatisfy(task -> assertThat(task.requirementId()).isIn("AC-1", "AC-2", "AC-3"));
        assertThat(plan.tasks()).extracting(TaskPlan.Task::id).doesNotHaveDuplicates();
    }

    @Test
    void theDesignDraftNamesTheAuditComponentTheStoryAsksFor() {
        long callsBefore = modelCalls(DESIGN_MODEL);

        ComponentDraft draft = this.catalog
                .require(AgentId.DESIGN_COMPONENTS, ComponentBrief.class, ComponentDraft.class)
                .run(new ComponentBrief(COMPLETE_STORY), Sessions.fresh());

        log.info("design.components on {} drafted {}: {}", DESIGN_MODEL, draft.names(), draft.rationale());
        assertThat(draft.names()).as("AC-3 asks for an audit record")
                .anySatisfy(name -> assertThat(name).containsIgnoringCase("audit"));
        assertThat(modelCalls(DESIGN_MODEL) - callsBefore).as("design ran on its own local model").isEqualTo(1);
    }

    private ReadinessVerdict review(String requirements) {
        AgentSession session = Sessions.fresh();
        GoldenSet.posted(this.memory, session.workId(), requirements);
        ReadinessVerdict verdict = readiness().run(new RequirementsDocument(requirements), session);
        log.info("readiness on {} judged {} as {} (confidence {}, missing {}, cited {}): {}", DECISION_MODEL,
                requirements.lines().findFirst().orElse(""), verdict.status(), verdict.confidence(), verdict.missing(),
                verdict.criteriaChecklist(), verdict.rationale());
        return verdict;
    }

    private Agent<RequirementsDocument, ReadinessVerdict> readiness() {
        return this.catalog.require(AgentId.READINESS, RequirementsDocument.class, ReadinessVerdict.class);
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
