package com.davidparry.factory.live;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.embabel.agent.api.common.ExecutingOperationContext;
import com.embabel.common.textio.template.TemplateRenderer;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.ai.observation.conventions.AiObservationMetricAttributes;
import org.springframework.ai.observation.conventions.AiObservationMetricNames;
import org.springframework.ai.observation.conventions.AiTokenType;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.ModelCatalog;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.Unreachable;

import static com.davidparry.factory.contract.ContractNames.unique;
import static com.davidparry.factory.live.GoldenSet.COMPLETE_STORY;
import static com.davidparry.factory.live.GoldenSet.COMPLETE_STORY_DRAFT;
import static com.davidparry.factory.live.GoldenSet.CONTRADICTORY_SHIPPING;
import static com.davidparry.factory.live.GoldenSet.UNDEFINED_RETENTION;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The readiness review and the traceability report on the judge as {@code application.yml} ships
 * it, inside this JVM: the golden set a model passes before it may judge. Every other test reads
 * {@code src/test/resources/config/application.yml} too, which moves the judge to Ollama, so this one
 * reads only the application's own configuration, with a run owner, no embedding model to download,
 * and design's provider refused so that no call leaves the machine.
 *
 * <p>Opt-in with {@code mvn verify -Pmodeljars -pl factory-app -am -Dchapters.skip=true}, which
 * starts the test JVM with the Vector API and native access. The first review downloads the model's
 * weights, 2 to 5 GB, into {@code ~/.modeljars/cache}, and every call runs on the CPU. Measure
 * another packaged marker with {@code -Dlive.decision.model}, with its thinking on or off with
 * {@code -Dlive.decision.think}, and with room for that thinking with
 * {@code -Dlive.decision.max-tokens}.
 */
@SpringBootTest(properties = { "spring.config.location=classpath:/", "factory.governance.owner=live-suite",
        "embabel.agent.platform.models.onnx.embeddings.enabled=false" })
@Timeout(value = 30, unit = TimeUnit.MINUTES)
class ReviewModelJarsIT {

    private static final Logger log = LoggerFactory.getLogger(ReviewModelJarsIT.class);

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

    @Autowired
    private ModelCatalog models;

    private LiveSteps steps;

    @DynamicPropertySource
    static void judgeOnTheChosenMarker(DynamicPropertyRegistry registry) {
        String model = System.getProperty("live.decision.model");
        if (model != null) {
            registry.add("factory.models.decision.model", () -> model);
        }
        overrideIfSet(registry, "live.decision.think", "factory.models.decision.think");
        overrideIfSet(registry, "live.decision.max-tokens", "factory.models.decision.max-tokens");
        registry.add("spring.ai.anthropic.base-url", Unreachable::baseUrl);
        registry.add("spring.ai.openai.base-url", Unreachable::baseUrl);
    }

    @BeforeEach
    void steps() {
        this.steps = new LiveSteps(this.contexts, this.packs, this.templates);
    }

    @Test
    void theJudgeRunsInsideTheJvm() {
        assertThat(judge().provider()).isEqualTo(ModelProvider.MODELJARS);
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
     * are on the run's blackboard while it waits for the answer, and the one call in this JVM is
     * timed and its tokens counted.
     */
    @Test
    void theReviewIsWrittenToTheBlackboardAndReported() {
        String model = judge().model();
        WorkId work = new WorkId(unique("live-review"));
        double appendedBefore = counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome",
                "appended");
        long callsBefore = modelCalls(model);
        double tokensBefore = tokens(model, AiTokenType.TOTAL);

        RunResult result = this.runs.start(RunRequest.of(work), UNDEFINED_RETENTION);

        assertThat(result.status()).as(result.reason()).isEqualTo(RunStatus.WAITING);
        List<Object> board = this.runs.board(work).orElseThrow();
        assertThat(board).filteredOn(ReadinessVerdict.class::isInstance).hasSize(1);
        assertThat(board).filteredOn(StepAttempt.class::isInstance).singleElement()
                .satisfies(attempt -> assertThat(((StepAttempt) attempt).succeeded()).isTrue());
        assertThat(counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome", "appended")
                - appendedBefore).isEqualTo(1);
        assertThat(modelCalls(model) - callsBefore).as("Spring AI times the call in this JVM").isEqualTo(1);
        assertThat(tokens(model, AiTokenType.TOTAL) - tokensBefore).as("and counts its tokens").isPositive();
    }

    @Test
    void theTraceabilityReportListsTheIdsTheDraftCites() {
        ModelSettings judge = judge();
        long started = System.nanoTime();

        TraceabilityReport report = this.steps.ask(AgentId.TRACEABILITY, TraceabilityReport.class, COMPLETE_STORY,
                COMPLETE_STORY_DRAFT);

        log.info("traceability on {} (think {}, max-tokens {}) listed {} in {} s", judge.model(), judge.think(),
                judge.maxTokens(), report.coveredRequirementIds(),
                Duration.ofNanos(System.nanoTime() - started).toSeconds());
        assertThat(report.coveredRequirementIds()).containsOnly("AC-1", "AC-2", "AC-3");
    }

    private static void overrideIfSet(DynamicPropertyRegistry registry, String switchName, String property) {
        String value = System.getProperty(switchName);
        if (value != null) {
            registry.add(property, () -> value);
        }
    }

    private ReadinessVerdict review(String requirements) {
        ModelSettings judge = judge();
        double outputBefore = tokens(judge.model(), AiTokenType.OUTPUT);
        long started = System.nanoTime();

        ReadinessVerdict verdict = this.steps.review(requirements);

        log.info("readiness on {} (think {}, max-tokens {}) judged {} as {} in {} s with {} output tokens "
                + "(confidence {}, missing {}, cited {}): {}", judge.model(), judge.think(), judge.maxTokens(),
                requirements.lines().findFirst().orElse(""), verdict.status(),
                Duration.ofNanos(System.nanoTime() - started).toSeconds(),
                (long) (tokens(judge.model(), AiTokenType.OUTPUT) - outputBefore), verdict.confidence(),
                verdict.missing(), verdict.criteriaChecklist(), verdict.rationale());
        return verdict;
    }

    private ModelSettings judge() {
        return this.models.role(ModelRole.DECISION).primary();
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

    private double tokens(String model, AiTokenType type) {
        return this.meters.find(AiObservationMetricNames.TOKEN_USAGE.value())
                .tag(ChatModelObservationDocumentation.LowCardinalityKeyNames.REQUEST_MODEL.asString(), model)
                .tag(AiObservationMetricAttributes.TOKEN_TYPE.value(), type.value())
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
