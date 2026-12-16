package com.davidparry.factory.live;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.observation.ChatModelObservationDocumentation;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.ai.observation.conventions.AiObservationMetricAttributes;
import org.springframework.ai.observation.conventions.AiObservationMetricNames;
import org.springframework.ai.observation.conventions.AiTokenType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.testsupport.Sessions;

import static com.davidparry.factory.live.GoldenSet.COMPLETE_STORY;
import static com.davidparry.factory.live.GoldenSet.COMPLETE_STORY_DRAFT;
import static com.davidparry.factory.live.GoldenSet.CONTRADICTORY_SHIPPING;
import static com.davidparry.factory.live.GoldenSet.UNDEFINED_RETENTION;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The readiness review and the traceability report on the judge as {@code application.yml} ships
 * it, inside this JVM: the golden set a model passes before it may judge. Every other test reads
 * {@code src/test/resources/config/application.yml} too, which moves the judge to Ollama, so this one
 * reads only the application's own configuration.
 *
 * <p>Opt-in with {@code mvn verify -Pmodeljars -pl factory-app -am -Dchapters.skip=true}, which
 * starts the test JVM with the Vector API and native access. The first review downloads the model's
 * weights, 2 to 5 GB, into {@code ~/.modeljars/cache}, and every call runs on the CPU. Measure
 * another packaged marker with {@code -Dlive.decision.model}, with its thinking on or off with
 * {@code -Dlive.decision.think}, and with room for that thinking with
 * {@code -Dlive.decision.max-tokens}. Design keeps its configured model, which this suite never calls.
 * The canary is off, so its checks do not share the CPU with the reviews or drop the judge midway.
 */
@SpringBootTest(properties = { "spring.config.location=classpath:/", "factory.canary.enabled=false" })
@Timeout(value = 30, unit = TimeUnit.MINUTES)
class ReviewModelJarsIT {

    private static final Logger log = LoggerFactory.getLogger(ReviewModelJarsIT.class);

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

    @Autowired
    private GuardedChatClientFactory models;

    @DynamicPropertySource
    static void judgeOnTheChosenMarker(DynamicPropertyRegistry registry) {
        String model = System.getProperty("live.decision.model");
        if (model != null) {
            registry.add("factory.models.decision.model", () -> model);
            // application.yml allows only the judge it ships, and this suite measures candidates.
            registry.add("factory.models.allowed", () -> "");
        }
        overrideIfSet(registry, "live.decision.think", "factory.models.decision.think");
        overrideIfSet(registry, "live.decision.max-tokens", "factory.models.decision.max-tokens");
        registry.add("factory.models.verify-limits", () -> true);
    }

    @Test
    void theJudgeRunsInsideTheJvmOnAMarkerThatAgreesWithItsProfile() {
        ModelLimitsVerifier.RoleLimits limits = this.limits.check(ModelRole.DECISION);

        log.info("{} on {}: {} ({})", ModelRole.DECISION, limits.model(), limits.status(), limits.detail());
        assertThat(judge().provider()).isEqualTo(ModelProvider.MODELJARS);
        assertThat(limits.status()).as(limits.detail()).isEqualTo(ModelLimitsVerifier.Status.VERIFIED);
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
        String model = judge().model();
        AgentSession session = Sessions.fresh();
        double appendedBefore = counter(AppMeters.MEMORY_WRITE, "step", AgentId.READINESS.value(), "outcome",
                "appended");
        long callsBefore = modelCalls(model);
        double tokensBefore = tokens(model, AiTokenType.TOTAL);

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
        assertThat(modelCalls(model) - callsBefore).as("Spring AI times the call in this JVM").isEqualTo(1);
        assertThat(tokens(model, AiTokenType.TOTAL) - tokensBefore).as("and counts its tokens").isPositive();
    }

    @Test
    void theTraceabilityReportListsTheIdsTheDraftCites() {
        ResolvedModel judge = judge();
        AgentSession session = Sessions.fresh();
        GoldenSet.drafted(this.memory, this.codec, session.workId());
        long started = System.nanoTime();

        TraceabilityReport report = this.catalog
                .require(AgentId.TRACEABILITY, RequirementsAndDraft.class, TraceabilityReport.class)
                .run(new RequirementsAndDraft(COMPLETE_STORY, COMPLETE_STORY_DRAFT), session);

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
        ResolvedModel judge = judge();
        double outputBefore = tokens(judge.model(), AiTokenType.OUTPUT);
        long started = System.nanoTime();

        AgentSession session = Sessions.fresh();
        GoldenSet.posted(this.memory, session.workId(), requirements);
        ReadinessVerdict verdict = readiness().run(new RequirementsDocument(requirements), session);

        log.info("readiness on {} (think {}, max-tokens {}) judged {} as {} in {} s with {} output tokens "
                + "(confidence {}, missing {}, cited {}): {}", judge.model(), judge.think(), judge.maxTokens(),
                requirements.lines().findFirst().orElse(""), verdict.status(),
                Duration.ofNanos(System.nanoTime() - started).toSeconds(),
                (long) (tokens(judge.model(), AiTokenType.OUTPUT) - outputBefore), verdict.confidence(),
                verdict.missing(), verdict.criteriaChecklist(), verdict.rationale());
        return verdict;
    }

    private ResolvedModel judge() {
        return this.models.resolve(ModelRole.DECISION);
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
